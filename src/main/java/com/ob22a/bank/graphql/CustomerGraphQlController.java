package com.ob22a.bank.graphql;

import com.ob22a.bank.model.Account;
import com.ob22a.bank.model.Customer;
import com.ob22a.bank.model.LedgerTransaction;
import com.ob22a.bank.repository.CustomerRepository;
import com.ob22a.bank.security.RequestContext;
import com.ob22a.bank.service.AccountService;
import com.ob22a.bank.service.MoneyUtil;
import com.ob22a.bank.service.TransferService;
import com.ob22a.bank.web.dto.CreateTransferRequest;
import com.ob22a.bank.web.dto.TransferResponse;
import com.ob22a.bank.web.error.ApiException;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.BatchMapping;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class CustomerGraphQlController {

    private final CustomerRepository customerRepository;
    private final AccountService accountService;
    private final TransferService transferService;

    public CustomerGraphQlController(
            CustomerRepository customerRepository,
            AccountService accountService,
            TransferService transferService) {
        this.customerRepository = customerRepository;
        this.accountService = accountService;
        this.transferService = transferService;
    }

    @QueryMapping
    public Customer me() {
        String userId = RequestContext.requireUserId();
        return customerRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Customer Not Found", "Unknown user"));
    }

    @SchemaMapping(typeName = "Customer", field = "accounts")
    public List<Account> accounts(Customer customer) {
        return accountService.listOwnedAccountsRaw(customer.getId());
    }

    /**
     * Lab 5 N+1 fix: one query loads transactions for many accounts.
     */
    @BatchMapping(typeName = "Account", field = "transactions")
    public Map<Account, List<LedgerTransaction>> transactions(List<Account> accounts) {
        List<String> ids = accounts.stream().map(Account::getId).toList();
        List<LedgerTransaction> all = accountService.recentTransactionsForAccounts(ids);

        Map<String, List<LedgerTransaction>> byAccount = new HashMap<>();
        for (LedgerTransaction tx : all) {
            byAccount.computeIfAbsent(tx.getAccountId(), key -> new ArrayList<>());
            List<LedgerTransaction> bucket = byAccount.get(tx.getAccountId());
            if (bucket.size() < 5) {
                bucket.add(tx);
            }
        }

        Map<Account, List<LedgerTransaction>> result = new HashMap<>();
        for (Account account : accounts) {
            result.put(account, byAccount.getOrDefault(account.getId(), List.of()));
        }
        return result;
    }

    @SchemaMapping(typeName = "Account", field = "balance")
    public String balance(Account account) {
        return MoneyUtil.toPlainString(account.getBalance());
    }

    @SchemaMapping(typeName = "LedgerTransaction", field = "amount")
    public String amount(LedgerTransaction tx) {
        return MoneyUtil.toPlainString(tx.getAmount());
    }

    @SchemaMapping(typeName = "LedgerTransaction", field = "bookedAt")
    public String bookedAt(LedgerTransaction tx) {
        return tx.getBookedAt().toString();
    }

    @MutationMapping
    public TransferResponse createTransfer(@Argument CreateTransferInput input) {
        CreateTransferRequest request = new CreateTransferRequest(
                input.fromAccountId(),
                input.toAccountId(),
                input.amount(),
                input.currency()
        );
        return transferService.createTransfer(request, input.idempotencyKey());
    }

    public record CreateTransferInput(
            String fromAccountId,
            String toAccountId,
            String amount,
            String currency,
            String idempotencyKey
    ) {}
}
