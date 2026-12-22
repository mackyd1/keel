package com.mackyd1.keel.domain;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "accounts")
public class LedgerAccount {

	public static final UUID ISSUANCE_CAD = UUID.fromString("00000000-0000-0000-0000-000000000001");

	@Id
	private UUID id;

	@Column(name = "owner_id")
	private UUID ownerId;

	@Column(nullable = false, length = 80)
	private String name;

	@Column(nullable = false, length = 3)
	private String currency;

	@Column(name = "balance_cents", nullable = false)
	private long balanceCents;

	@Column(name = "system_account", nullable = false)
	private boolean systemAccount;

	@Column(name = "created_at", nullable = false)
	private Instant createdAt;

	protected LedgerAccount() {
	}

	public LedgerAccount(UUID id, UUID ownerId, String name, String currency, Instant createdAt) {
		this.id = id;
		this.ownerId = ownerId;
		this.name = name;
		this.currency = currency;
		this.balanceCents = 0;
		this.systemAccount = false;
		this.createdAt = createdAt;
	}

	public void debit(long amountCents) {
		if (!systemAccount && balanceCents < amountCents) {
			throw new IllegalStateException("insufficient funds");
		}
		balanceCents -= amountCents;
	}

	public void credit(long amountCents) {
		balanceCents += amountCents;
	}

	public UUID getId() {
		return id;
	}

	public UUID getOwnerId() {
		return ownerId;
	}

	public String getName() {
		return name;
	}

	public String getCurrency() {
		return currency;
	}

	public long getBalanceCents() {
		return balanceCents;
	}

	public boolean isSystemAccount() {
		return systemAccount;
	}

	public Instant getCreatedAt() {
		return createdAt;
	}
}
