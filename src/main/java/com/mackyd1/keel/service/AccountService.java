package com.mackyd1.keel.service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mackyd1.keel.api.ApiException;
import com.mackyd1.keel.api.dto.AccountDtos.AccountResponse;
import com.mackyd1.keel.api.dto.AccountDtos.LedgerEntryResponse;
import com.mackyd1.keel.api.dto.TransferDtos.TransferResponse;
import com.mackyd1.keel.domain.LedgerAccount;
import com.mackyd1.keel.repo.LedgerAccountRepository;
import com.mackyd1.keel.repo.LedgerEntryRepository;

@Service
public class AccountService {

	private final LedgerAccountRepository accounts;
	private final LedgerEntryRepository entries;
	private final TransferService transfers;
	private final CurrentUser currentUser;

	public AccountService(
			LedgerAccountRepository accounts,
			LedgerEntryRepository entries,
			TransferService transfers,
			CurrentUser currentUser) {
		this.accounts = accounts;
		this.entries = entries;
		this.transfers = transfers;
		this.currentUser = currentUser;
	}

	@Transactional
	public AccountResponse create(String name, String currency) {
		UUID ownerId = currentUser.id();
		String normalizedCurrency = currency.trim().toUpperCase(Locale.ROOT);
		if (!"CAD".equals(normalizedCurrency)) {
			throw ApiException.badRequest("unsupported_currency", "This demo ledger currently supports CAD only");
		}
		LedgerAccount account = accounts.save(new LedgerAccount(
				UUID.randomUUID(),
				ownerId,
				name.trim(),
				normalizedCurrency,
				Instant.now()));
		return AccountResponse.from(account);
	}

	@Transactional(readOnly = true)
	public List<AccountResponse> listMine() {
		return accounts.findByOwnerIdOrderByCreatedAtAsc(currentUser.id()).stream()
				.map(AccountResponse::from)
				.toList();
	}

	@Transactional(readOnly = true)
	public AccountResponse getMine(UUID accountId) {
		return AccountResponse.from(requireOwned(accountId));
	}

	@Transactional(readOnly = true)
	public List<LedgerEntryResponse> entries(UUID accountId) {
		requireOwned(accountId);
		return entries.findByAccountIdOrderByCreatedAtDesc(accountId).stream()
				.map(LedgerEntryResponse::from)
				.toList();
	}

	@Transactional
	public TransferResponse deposit(UUID accountId, long amountCents, String idempotencyKey) {
		LedgerAccount destination = requireOwned(accountId);
		return TransferResponse.from(transfers.post(
				currentUser.id(),
				idempotencyKey,
				LedgerAccount.ISSUANCE_CAD,
				destination.getId(),
				amountCents,
				destination.getCurrency(),
				true));
	}

	private LedgerAccount requireOwned(UUID accountId) {
		return accounts.findByIdAndOwnerId(accountId, currentUser.id())
				.orElseThrow(() -> ApiException.notFound("Account not found"));
	}
}
