package com.mackyd1.keel.api.dto;

import java.time.Instant;
import java.util.UUID;

import com.mackyd1.keel.domain.Transfer;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

public final class TransferDtos {

	private TransferDtos() {
	}

	public record CreateTransferRequest(
			@NotNull UUID fromAccountId,
			@NotNull UUID toAccountId,
			@Positive long amountCents,
			@NotBlank @Pattern(regexp = "^[A-Z]{3}$") String currency) {
	}

	public record TransferResponse(
			UUID id,
			UUID fromAccountId,
			UUID toAccountId,
			long amountCents,
			String currency,
			String idempotencyKey,
			Instant createdAt) {

		public static TransferResponse from(Transfer transfer) {
			return new TransferResponse(
					transfer.getId(),
					transfer.getFromAccountId(),
					transfer.getToAccountId(),
					transfer.getAmountCents(),
					transfer.getCurrency(),
					transfer.getIdempotencyKey(),
					transfer.getCreatedAt());
		}
	}
}
