package com.mackyd1.keel.service;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mackyd1.keel.api.ApiException;
import com.mackyd1.keel.api.dto.TransferDtos.CreateTransferRequest;
import com.mackyd1.keel.api.dto.TransferDtos.TransferResponse;
import com.mackyd1.keel.domain.LedgerAccount;
import com.mackyd1.keel.domain.LedgerEntry;
import com.mackyd1.keel.domain.Transfer;
import com.mackyd1.keel.repo.LedgerAccountRepository;
import com.mackyd1.keel.repo.LedgerEntryRepository;
import com.mackyd1.keel.repo.TransferRepository;

@Service
public class TransferService {

	private final TransferRepository transfers;
	private final LedgerAccountRepository accounts;
	private final LedgerEntryRepository entries;
	private final CurrentUser currentUser;

	public TransferService(
			TransferRepository transfers,
			LedgerAccountRepository accounts,
			LedgerEntryRepository entries,
			CurrentUser currentUser) {
		this.transfers = transfers;
		this.accounts = accounts;
		this.entries = entries;
		this.currentUser = currentUser;
	}

	@Transactional
	public TransferResponse create(CreateTransferRequest request, String idempotencyKey) {
		UUID userId = currentUser.id();
		LedgerAccount from = accounts.findByIdAndOwnerId(request.fromAccountId(), userId)
				.orElseThrow(() -> ApiException.notFound("Source account not found"));
		LedgerAccount to = accounts.findById(request.toAccountId())
				.orElseThrow(() -> ApiException.notFound("Destination account not found"));
		if (to.isSystemAccount()) {
			throw ApiException.badRequest("invalid_destination", "Transfers to the issuance account are not allowed");
		}
		return TransferResponse.from(post(
				userId,
				idempotencyKey,
				from.getId(),
				to.getId(),
				request.amountCents(),
				request.currency().trim().toUpperCase(Locale.ROOT),
				false));
	}

	@Transactional(readOnly = true)
	public TransferResponse getMine(UUID transferId) {
		return transfers.findByIdAndRequestedBy(transferId, currentUser.id())
				.map(TransferResponse::from)
				.orElseThrow(() -> ApiException.notFound("Transfer not found"));
	}

	Transfer post(
			UUID requestedBy,
			String idempotencyKey,
			UUID fromAccountId,
			UUID toAccountId,
			long amountCents,
			String currency,
			boolean deposit) {
		String key = requireIdempotencyKey(idempotencyKey);
		if (fromAccountId.equals(toAccountId)) {
			throw ApiException.badRequest("same_account", "Source and destination must be different accounts");
		}
		if (amountCents <= 0) {
			throw ApiException.badRequest("invalid_amount", "amountCents must be positive");
		}

		return transfers.findByRequestedByAndIdempotencyKey(requestedBy, key)
				.map(existing -> replay(existing, fromAccountId, toAccountId, amountCents, currency))
				.orElseGet(() -> insert(requestedBy, key, fromAccountId, toAccountId, amountCents, currency, deposit));
	}

	private Transfer replay(Transfer existing, UUID fromAccountId, UUID toAccountId, long amountCents, String currency) {
		if (!existing.matches(fromAccountId, toAccountId, amountCents, currency)) {
			throw ApiException.conflict(
					"idempotency_conflict",
					"Idempotency-Key was already used with a different transfer payload");
		}
		return existing;
	}

	private Transfer insert(
			UUID requestedBy,
			String key,
			UUID fromAccountId,
			UUID toAccountId,
			long amountCents,
			String currency,
			boolean deposit) {
		LockedPair locked = lockInOrder(fromAccountId, toAccountId);
		LedgerAccount from = locked.from();
		LedgerAccount to = locked.to();

		if (!from.getCurrency().equals(currency) || !to.getCurrency().equals(currency)) {
			throw ApiException.badRequest("currency_mismatch", "Both accounts and the transfer must use the same currency");
		}
		if (!deposit && !requestedBy.equals(from.getOwnerId())) {
			throw ApiException.notFound("Source account not found");
		}
		if (!from.isSystemAccount() && from.getBalanceCents() < amountCents) {
			throw ApiException.conflict("insufficient_funds", "Source account does not have enough available balance");
		}

		Instant now = Instant.now();
		Transfer transfer = new Transfer(
				UUID.randomUUID(),
				requestedBy,
				key,
				fromAccountId,
				toAccountId,
				amountCents,
				currency,
				now);
		try {
			transfers.saveAndFlush(transfer);
		} catch (DataIntegrityViolationException ex) {
			return transfers.findByRequestedByAndIdempotencyKey(requestedBy, key)
					.map(existing -> replay(existing, fromAccountId, toAccountId, amountCents, currency))
					.orElseThrow(() -> ex);
		}

		from.debit(amountCents);
		to.credit(amountCents);
		entries.save(new LedgerEntry(UUID.randomUUID(), transfer.getId(), from.getId(), -amountCents, now));
		entries.save(new LedgerEntry(UUID.randomUUID(), transfer.getId(), to.getId(), amountCents, now));
		return transfer;
	}

	private LockedPair lockInOrder(UUID fromAccountId, UUID toAccountId) {
		UUID first = fromAccountId.compareTo(toAccountId) < 0 ? fromAccountId : toAccountId;
		UUID second = first.equals(fromAccountId) ? toAccountId : fromAccountId;
		LedgerAccount lockedFirst = accounts.findByIdForUpdate(first)
				.orElseThrow(() -> ApiException.notFound("Account not found"));
		LedgerAccount lockedSecond = accounts.findByIdForUpdate(second)
				.orElseThrow(() -> ApiException.notFound("Account not found"));
		LedgerAccount from = lockedFirst.getId().equals(fromAccountId) ? lockedFirst : lockedSecond;
		LedgerAccount to = lockedFirst.getId().equals(toAccountId) ? lockedFirst : lockedSecond;
		return new LockedPair(from, to);
	}

	private static String requireIdempotencyKey(String idempotencyKey) {
		if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 80) {
			throw ApiException.badRequest("missing_idempotency_key", "Idempotency-Key header is required (1-80 characters)");
		}
		return idempotencyKey.trim();
	}

	private record LockedPair(LedgerAccount from, LedgerAccount to) {
	}
}
