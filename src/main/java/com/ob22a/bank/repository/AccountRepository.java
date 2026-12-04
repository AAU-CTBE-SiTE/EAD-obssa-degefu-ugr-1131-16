package com.ob22a.bank.repository;

import com.ob22a.bank.model.Account;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AccountRepository extends JpaRepository<Account, String> {

    List<Account> findByOwnerIdOrderByIdAsc(String ownerId, Pageable pageable);

    List<Account> findByOwnerIdAndIdGreaterThanOrderByIdAsc(String ownerId, String afterId, Pageable pageable);

    Optional<Account> findByIdAndOwnerId(String id, String ownerId);

    List<Account> findByOwnerIdOrderByIdAsc(String ownerId);
}
