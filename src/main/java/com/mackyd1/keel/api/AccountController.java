package com.mackyd1.keel.api;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.mackyd1.keel.api.dto.AccountDtos.AccountResponse;
import com.mackyd1.keel.api.dto.AccountDtos.CreateAccountRequest;
import com.mackyd1.keel.api.dto.AccountDtos.DepositRequest;
import com.mackyd1.keel.api.dto.AccountDtos.LedgerEntryResponse;
import com.mackyd1.keel.api.dto.TransferDtos.TransferResponse;
import com.mackyd1.keel.service.AccountService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/accounts")
public class AccountController {

	private final AccountService accountService;

	public AccountController(AccountService accountService) {
		this.accountService = accountService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public AccountResponse create(@Valid @RequestBody CreateAccountRequest request) {
		return accountService.create(request.name(), request.currency());
	}

	@GetMapping
	public List<AccountResponse> list() {
		return accountService.listMine();
	}

	@GetMapping("/{accountId}")
	public AccountResponse get(@PathVariable UUID accountId) {
		return accountService.getMine(accountId);
	}

	@GetMapping("/{accountId}/entries")
	public List<LedgerEntryResponse> entries(@PathVariable UUID accountId) {
		return accountService.entries(accountId);
	}

	@PostMapping("/{accountId}/deposits")
	@ResponseStatus(HttpStatus.CREATED)
	public TransferResponse deposit(
			@PathVariable UUID accountId,
			@RequestHeader("Idempotency-Key") String idempotencyKey,
			@Valid @RequestBody DepositRequest request) {
		return accountService.deposit(accountId, request.amountCents(), idempotencyKey);
	}
}
