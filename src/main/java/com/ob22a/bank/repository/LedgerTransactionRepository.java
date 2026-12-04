package com.ob22a.bank.repository;

import com.ob22a.bank.model.LedgerTransaction;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Collection;
import java.util.List;

public interface LedgerTransactionRepository extends JpaRepository<LedgerTransaction, String> {

    List<LedgerTransaction> findByAccountIdOrderByBookedAtDesc(String accountId, Pageable pageable);

    List<LedgerTransaction> findByAccountIdInOrderByBookedAtDesc(Collection<String> accountIds);
}
