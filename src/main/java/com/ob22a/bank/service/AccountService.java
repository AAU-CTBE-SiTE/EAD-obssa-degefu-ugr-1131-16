package com.ob22a.bank.service;

import com.ob22a.bank.model.Account;
import com.ob22a.bank.model.LedgerTransaction;
import com.ob22a.bank.repository.AccountRepository;
import com.ob22a.bank.repository.LedgerTransactionRepository;
import com.ob22a.bank.security.RequestContext;
import com.ob22a.bank.web.dto.AccountPageResponse;
import com.ob22a.bank.web.dto.AccountResponse;
import com.ob22a.bank.web.dto.CreateAccountRequest;
import com.ob22a.bank.web.dto.PatchAccountRequest;
import com.ob22a.bank.web.dto.TransactionResponse;
import com.ob22a.bank.web.error.ApiException;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class AccountService {

    private final AccountRepository accountRepository;
    private final LedgerTransactionRepository ledgerTransactionRepository;

    public AccountService(
            AccountRepository accountRepository,
            LedgerTransactionRepository ledgerTransactionRepository) {
        this.accountRepository = accountRepository;
        this.ledgerTransactionRepository = ledgerTransactionRepository;
    }

    @Transactional(readOnly = true)
    public AccountPageResponse listAccounts(String ownerFilter, Integer limit, String after) {
        String currentUser = RequestContext.requireUserId();
        // BOLA: callers may only list their own accounts. owner= is accepted but must match.
        if (ownerFilter != null && !ownerFilter.isBlank() && !ownerFilter.equals(currentUser)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Forbidden", "Cannot list another owner's accounts");
        }

        int pageSize = normalizeLimit(limit);
        List<Account> accounts;
        if (after == null || after.isBlank()) {
            accounts = accountRepository.findByOwnerIdOrderByIdAsc(currentUser, PageRequest.of(0, pageSize + 1));
        } else {
            accounts = accountRepository.findByOwnerIdAndIdGreaterThanOrderByIdAsc(
                    currentUser, after, PageRequest.of(0, pageSize + 1));
        }

        String nextCursor = null;
        if (accounts.size() > pageSize) {
            Account lastKept = accounts.get(pageSize - 1);
            nextCursor = lastKept.getId();
            accounts = accounts.subList(0, pageSize);
        }

        return new AccountPageResponse(
                accounts.stream().map(this::toResponse).toList(),
                nextCursor,
                pageSize
        );
    }

    @Transactional(readOnly = true)
    public AccountResponse getAccount(String accountId) {
        return toResponse(requireOwnedAccount(accountId));
    }

    @Transactional
    public AccountResponse createAccount(CreateAccountRequest request) {
        String currentUser = RequestContext.requireUserId();
        Account account = new Account();
        account.setId("ACC-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase());
        account.setOwnerId(currentUser);
        account.setBalance(MoneyUtil.parseDecimalString(request.openingBalance()));
        account.setCurrency(request.currency());
        return toResponse(accountRepository.save(account));
    }

    @Transactional(readOnly = true)
    public List<TransactionResponse> listTransactions(String accountId) {
        requireOwnedAccount(accountId);
        return ledgerTransactionRepository
                .findByAccountIdOrderByBookedAtDesc(accountId, PageRequest.of(0, 50))
                .stream()
                .map(this::toTransactionResponse)
                .toList();
    }

    @Transactional
    public AccountResponse patchAccount(String accountId, PatchAccountRequest request, long expectedVersion) {
        Account account = requireOwnedAccount(accountId);
        if (!account.getVersion().equals(expectedVersion)) {
            throw new ApiException(
                    HttpStatus.PRECONDITION_FAILED,
                    "Stale ETag",
                    "If-Match does not match the current account version"
            );
        }
        if (request.balance() != null) {
            account.setBalance(MoneyUtil.parseDecimalString(request.balance()));
        }
        return toResponse(accountRepository.save(account));
    }

    public Account requireOwnedAccount(String accountId) {
        String currentUser = RequestContext.requireUserId();
        return accountRepository.findByIdAndOwnerId(accountId, currentUser)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "Account Not Found",
                        "Account " + accountId + " was not found for the current user"
                ));
    }

    public Account requireAccount(String accountId) {
        return accountRepository.findById(accountId)
                .orElseThrow(() -> new ApiException(
                        HttpStatus.NOT_FOUND,
                        "Account Not Found",
                        "Account " + accountId + " was not found"
                ));
    }

    public AccountResponse toResponse(Account account) {
        return new AccountResponse(
                account.getId(),
                account.getOwnerId(),
                MoneyUtil.toPlainString(account.getBalance()),
                account.getCurrency(),
                account.getVersion() == null ? 0L : account.getVersion()
        );
    }

    private TransactionResponse toTransactionResponse(LedgerTransaction tx) {
        return new TransactionResponse(
                tx.getId(),
                tx.getAccountId(),
                MoneyUtil.toPlainString(tx.getAmount()),
                tx.getBookedAt(),
                tx.getTransferId(),
                tx.getDescription()
        );
    }

    private int normalizeLimit(Integer limit) {
        if (limit == null) {
            return 20;
        }
        if (limit < 1) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Invalid limit", "limit must be >= 1");
        }
        return Math.min(limit, 100);
    }

    @Transactional(readOnly = true)
    public List<Account> listOwnedAccountsRaw(String ownerId) {
        return accountRepository.findByOwnerIdOrderByIdAsc(ownerId);
    }

    @Transactional(readOnly = true)
    public List<LedgerTransaction> recentTransactions(String accountId, int first) {
        return ledgerTransactionRepository.findByAccountIdOrderByBookedAtDesc(
                accountId, PageRequest.of(0, first));
    }

    @Transactional(readOnly = true)
    public List<LedgerTransaction> recentTransactionsForAccounts(List<String> accountIds) {
        if (accountIds.isEmpty()) {
            return List.of();
        }
        return ledgerTransactionRepository.findByAccountIdInOrderByBookedAtDesc(accountIds);
    }

    @Transactional
    public void applyBalanceDelta(Account account, BigDecimal delta) {
        account.setBalance(account.getBalance().add(delta));
        accountRepository.save(account);
    }
}
