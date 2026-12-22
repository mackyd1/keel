package com.mackyd1.keel.api.dto;

import java.time.Instant;
import java.util.UUID;

import com.mackyd1.keel.domain.LedgerAccount;
import com.mackyd1.keel.domain.LedgerEntry;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public final class AccountDtos {

	private AccountDtos() {
	}

	public record CreateAccountRequest(
			@NotBlank @Size(max = 80) String name,
			@NotBlank @Pattern(regexp = "^[A-Z]{3}$") String currency) {
	}

	public record DepositRequest(@Positive long amountCents) {
	}

	public record AccountResponse(
			UUID id,
			String name,
			String currency,
			long balanceCents,
			Instant createdAt) {

		public static AccountResponse from(LedgerAccount account) {
			return new AccountResponse(
					account.getId(),
					account.getName(),
					account.getCurrency(),
					account.getBalanceCents(),
					account.getCreatedAt());
		}
	}

	public record LedgerEntryResponse(
			UUID id,
			UUID transferId,
			long amountCents,
			Instant createdAt) {

		public static LedgerEntryResponse from(LedgerEntry entry) {
			return new LedgerEntryResponse(
					entry.getId(),
					entry.getTransferId(),
					entry.getAmountCents(),
					entry.getCreatedAt());
		}
	}
}
