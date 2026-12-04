package com.ob22a.bank.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ob22a.bank.model.Account;
import com.ob22a.bank.model.IdempotencyRecord;
import com.ob22a.bank.model.IdempotencyStatus;
import com.ob22a.bank.model.LedgerTransaction;
import com.ob22a.bank.model.Transfer;
import com.ob22a.bank.model.TransferStatus;
import com.ob22a.bank.repository.IdempotencyRecordRepository;
import com.ob22a.bank.repository.LedgerTransactionRepository;
import com.ob22a.bank.repository.TransferRepository;
import com.ob22a.bank.security.RequestContext;
import com.ob22a.bank.web.dto.CreateTransferRequest;
import com.ob22a.bank.web.dto.TransferResponse;
import com.ob22a.bank.web.error.ApiException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

@Service
public class TransferService {

    private final TransferRepository transferRepository;
    private final LedgerTransactionRepository ledgerTransactionRepository;
    private final IdempotencyRecordRepository idempotencyRecordRepository;
    private final AccountService accountService;
    private final ObjectMapper objectMapper;

    public TransferService(
            TransferRepository transferRepository,
            LedgerTransactionRepository ledgerTransactionRepository,
            IdempotencyRecordRepository idempotencyRecordRepository,
            AccountService accountService,
            ObjectMapper objectMapper) {
        this.transferRepository = transferRepository;
        this.ledgerTransactionRepository = ledgerTransactionRepository;
        this.idempotencyRecordRepository = idempotencyRecordRepository;
        this.accountService = accountService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public TransferResponse getTransfer(String transferId) {
        Transfer transfer = transferRepository.findById(transferId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND, "Transfer Not Found", "Transfer " + transferId + " was not found"));

        // Caller must own the source account (BOLA for transfer reads)
        accountService.requireOwnedAccount(transfer.getFromAccountId());
        return toResponse(transfer);
    }

    @Transactional
    public TransferResponse createTransfer(CreateTransferRequest request, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Missing Idempotency-Key",
                    "POST /v1/transfers requires Idempotency-Key");
        }

        String requestHash = hashRequest(request);
        Optional<IdempotencyRecord> existing = idempotencyRecordRepository.findById(idempotencyKey);
        if (existing.isPresent()) {
            IdempotencyRecord record = existing.get();
            if (!record.getRequestHash().equals(requestHash)) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Idempotency Conflict",
                        "Idempotency-Key was reused with a different request body");
            }
            if (record.getStatus() == IdempotencyStatus.IN_PROGRESS) {
                throw new ApiException(HttpStatus.CONFLICT, "Transfer In Progress",
                        "A transfer with this Idempotency-Key is still being processed");
            }
            return transferRepository.findById(record.getTransferId())
                    .map(this::toResponse)
                    .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "Incomplete Idempotency Record",
                            "Stored transfer could not be replayed"));
        }

        IdempotencyRecord record = new IdempotencyRecord();
        record.setIdempotencyKey(idempotencyKey);
        record.setRequestHash(requestHash);
        record.setStatus(IdempotencyStatus.IN_PROGRESS);
        record.setCreatedAt(Instant.now());
        try {
            idempotencyRecordRepository.saveAndFlush(record);
        } catch (DataIntegrityViolationException ex) {
            // Another thread won the insert race — treat as concurrent in-progress / replay.
            IdempotencyRecord raced = idempotencyRecordRepository.findById(idempotencyKey)
                    .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "Transfer In Progress",
                            "A transfer with this Idempotency-Key is still being processed"));
            if (!raced.getRequestHash().equals(requestHash)) {
                throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Idempotency Conflict",
                        "Idempotency-Key was reused with a different request body");
            }
            if (raced.getStatus() == IdempotencyStatus.IN_PROGRESS || raced.getTransferId() == null) {
                throw new ApiException(HttpStatus.CONFLICT, "Transfer In Progress",
                        "A transfer with this Idempotency-Key is still being processed");
            }
            return transferRepository.findById(raced.getTransferId())
                    .map(this::toResponse)
                    .orElseThrow(() -> new ApiException(HttpStatus.CONFLICT, "Incomplete Idempotency Record",
                            "Stored transfer could not be replayed"));
        }

        TransferResponse response = executeTransfer(request, idempotencyKey);

        record.setStatus(IdempotencyStatus.COMPLETED);
        record.setTransferId(response.id());
        record.setResponseStatus(201);
        try {
            record.setResponseBody(objectMapper.writeValueAsString(response));
        } catch (Exception ex) {
            record.setResponseBody(response.id());
        }
        idempotencyRecordRepository.save(record);
        return response;
    }

    /**
     * Shared core used by REST, GraphQL mutation, and gRPC.
     */
    @Transactional
    public TransferResponse executeTransfer(CreateTransferRequest request, String idempotencyKey) {
        BigDecimal amount;
        try {
            amount = MoneyUtil.parseDecimalString(request.amount());
        } catch (ArithmeticException | NumberFormatException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid Amount", "amount must be a valid decimal string");
        }
        if (amount.signum() <= 0) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid Amount", "amount must be greater than zero");
        }
        if (request.fromAccountId().equals(request.toAccountId())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Invalid Transfer",
                    "fromAccountId and toAccountId must differ");
        }

        Account from = accountService.requireOwnedAccount(request.fromAccountId());
        Account to = accountService.requireAccount(request.toAccountId());

        if (!from.getCurrency().equals(request.currency()) || !to.getCurrency().equals(request.currency())) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Currency Mismatch",
                    "Transfer currency must match both accounts");
        }
        if (from.getBalance().compareTo(amount) < 0) {
            throw new ApiException(HttpStatus.UNPROCESSABLE_ENTITY, "Insufficient Funds",
                    "Source account does not have enough balance");
        }

        String transferId = "TR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        Instant now = Instant.now();

        from.setBalance(from.getBalance().subtract(amount));
        to.setBalance(to.getBalance().add(amount));

        Transfer transfer = new Transfer();
        transfer.setId(transferId);
        transfer.setFromAccountId(from.getId());
        transfer.setToAccountId(to.getId());
        transfer.setAmount(amount);
        transfer.setCurrency(request.currency());
        transfer.setStatus(TransferStatus.COMPLETED);
        transfer.setCreatedAt(now);
        transfer.setIdempotencyKey(idempotencyKey);
        transferRepository.save(transfer);

        ledgerTransactionRepository.save(ledger(from.getId(), amount.negate(), now, transferId, "Transfer debit"));
        ledgerTransactionRepository.save(ledger(to.getId(), amount, now, transferId, "Transfer credit"));

        return toResponse(transfer);
    }

    private LedgerTransaction ledger(
            String accountId, BigDecimal amount, Instant bookedAt, String transferId, String description) {
        LedgerTransaction tx = new LedgerTransaction();
        tx.setId("TX-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        tx.setAccountId(accountId);
        tx.setAmount(amount);
        tx.setBookedAt(bookedAt);
        tx.setTransferId(transferId);
        tx.setDescription(description);
        return tx;
    }

    public TransferResponse toResponse(Transfer transfer) {
        return new TransferResponse(
                transfer.getId(),
                transfer.getFromAccountId(),
                transfer.getToAccountId(),
                MoneyUtil.toPlainString(transfer.getAmount()),
                transfer.getCurrency(),
                transfer.getStatus().name(),
                transfer.getCreatedAt()
        );
    }

    private String hashRequest(CreateTransferRequest request) {
        try {
            String payload = objectMapper.writeValueAsString(request);
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(payload.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to hash transfer request", ex);
        }
    }
}
