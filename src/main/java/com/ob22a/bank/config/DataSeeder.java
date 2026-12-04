package com.ob22a.bank.config;

import com.ob22a.bank.model.Account;
import com.ob22a.bank.model.Customer;
import com.ob22a.bank.model.LedgerTransaction;
import com.ob22a.bank.repository.AccountRepository;
import com.ob22a.bank.repository.CustomerRepository;
import com.ob22a.bank.repository.LedgerTransactionRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;

@Component
public class DataSeeder implements CommandLineRunner {

    private final CustomerRepository customerRepository;
    private final AccountRepository accountRepository;
    private final LedgerTransactionRepository ledgerTransactionRepository;

    public DataSeeder(
            CustomerRepository customerRepository,
            AccountRepository accountRepository,
            LedgerTransactionRepository ledgerTransactionRepository) {
        this.customerRepository = customerRepository;
        this.accountRepository = accountRepository;
        this.ledgerTransactionRepository = ledgerTransactionRepository;
    }

    @Override
    public void run(String... args) {
        if (customerRepository.count() > 0) {
            return;
        }

        Customer alice = customer("USER-A", "Alice Owner");
        Customer bob = customer("USER-B", "Bob Owner");
        customerRepository.save(alice);
        customerRepository.save(bob);

        Account a1 = account("ACC-001", "USER-A", "1000.00");
        Account a2 = account("ACC-002", "USER-A", "250.00");
        Account a3 = account("ACC-003", "USER-B", "500.00");
        accountRepository.save(a1);
        accountRepository.save(a2);
        accountRepository.save(a3);

        ledgerTransactionRepository.save(tx("TX-SEED1", "ACC-001", "1000.00", "Opening balance"));
        ledgerTransactionRepository.save(tx("TX-SEED2", "ACC-002", "250.00", "Opening balance"));
        ledgerTransactionRepository.save(tx("TX-SEED3", "ACC-003", "500.00", "Opening balance"));
        ledgerTransactionRepository.save(tx("TX-SEED4", "ACC-001", "-50.00", "Card purchase"));
        ledgerTransactionRepository.save(tx("TX-SEED5", "ACC-001", "20.00", "Refund"));
    }

    private Customer customer(String id, String name) {
        Customer customer = new Customer();
        customer.setId(id);
        customer.setName(name);
        return customer;
    }

    private Account account(String id, String ownerId, String balance) {
        Account account = new Account();
        account.setId(id);
        account.setOwnerId(ownerId);
        account.setBalance(new BigDecimal(balance));
        account.setCurrency("ETB");
        return account;
    }

    private LedgerTransaction tx(String id, String accountId, String amount, String description) {
        LedgerTransaction tx = new LedgerTransaction();
        tx.setId(id);
        tx.setAccountId(accountId);
        tx.setAmount(new BigDecimal(amount));
        tx.setBookedAt(Instant.parse("2026-01-01T10:00:00Z"));
        tx.setDescription(description);
        return tx;
    }
}
