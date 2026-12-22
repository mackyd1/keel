package com.mackyd1.keel.repo;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import com.mackyd1.keel.domain.LedgerAccount;

import jakarta.persistence.LockModeType;

public interface LedgerAccountRepository extends JpaRepository<LedgerAccount, UUID> {

	List<LedgerAccount> findByOwnerIdOrderByCreatedAtAsc(UUID ownerId);

	Optional<LedgerAccount> findByIdAndOwnerId(UUID id, UUID ownerId);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("select a from LedgerAccount a where a.id = :id")
	Optional<LedgerAccount> findByIdForUpdate(@Param("id") UUID id);
}
