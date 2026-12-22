package com.mackyd1.keel.repo;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mackyd1.keel.domain.Transfer;

public interface TransferRepository extends JpaRepository<Transfer, UUID> {

	Optional<Transfer> findByRequestedByAndIdempotencyKey(UUID requestedBy, String idempotencyKey);

	Optional<Transfer> findByIdAndRequestedBy(UUID id, UUID requestedBy);
}
