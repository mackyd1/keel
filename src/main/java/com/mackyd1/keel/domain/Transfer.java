package com.mackyd1.keel.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "transfers")
public class Transfer {

	@Id
	private UUID id;

	@Column(name = "requested_by", nullable = false)
	private UUID requestedBy;

	@Column(name = "idempotency_key", nullable = false, length = 80)
	private String idempotencyKey;

	@Column(name = "from_account_id", nullable = false)
	private UUID fromAccountId;

	@Column(name = "to_account_id", nullable = false)
	private UUID toAccountId;

	@Column(name = "amount_cents", nullable = false)
	private long amountCents;

	@Column(nullable = false, length = 3)
	private String currency;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected Transfer() {
	}

	public Transfer(
			UUID id,
			UUID requestedBy,
			String idempotencyKey,
			UUID fromAccountId,
			UUID toAccountId,
			long amountCents,
			String currency,
			Instant createdAt) {
		this.id = id;
		this.requestedBy = requestedBy;
		this.idempotencyKey = idempotencyKey;
		this.fromAccountId = fromAccountId;
		this.toAccountId = toAccountId;
		this.amountCents = amountCents;
		this.currency = currency;
		this.createdAt = createdAt;
	}

	public boolean matches(UUID fromAccountId, UUID toAccountId, long amountCents, String currency) {
		return this.fromAccountId.equals(fromAccountId)
				&& this.toAccountId.equals(toAccountId)
				&& this.amountCents == amountCents
				&& this.currency.equals(currency);
	}

	public UUID getId() {
		return id;
	}

	public UUID getRequestedBy() {
		return requestedBy;
	}

	public String getIdempotencyKey() {
		return idempotencyKey;
	}

	public UUID getFromAccountId() {
		return fromAccountId;
	}

	public UUID getToAccountId() {
		return toAccountId;
	}

	public long getAmountCents() {
		return amountCents;
	}

	public String getCurrency() {
		return currency;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
