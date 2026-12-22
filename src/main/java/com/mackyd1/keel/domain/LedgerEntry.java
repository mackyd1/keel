package com.mackyd1.keel.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "ledger_entries")
public class LedgerEntry {

	@Id
	private UUID id;

	@Column(name = "transfer_id", nullable = false)
	private UUID transferId;

	@Column(name = "account_id", nullable = false)
	private UUID accountId;

	@Column(name = "amount_cents", nullable = false)
	private long amountCents;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected LedgerEntry() {
	}

	public LedgerEntry(UUID id, UUID transferId, UUID accountId, long amountCents, Instant createdAt) {
		this.id = id;
		this.transferId = transferId;
		this.accountId = accountId;
		this.amountCents = amountCents;
		this.createdAt = createdAt;
	}

	public UUID getId() {
		return id;
	}

	public UUID getTransferId() {
		return transferId;
	}

	public UUID getAccountId() {
		return accountId;
	}

	public long getAmountCents() {
		return amountCents;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
