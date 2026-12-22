package com.mackyd1.keel.api;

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

import com.mackyd1.keel.api.dto.TransferDtos.CreateTransferRequest;
import com.mackyd1.keel.api.dto.TransferDtos.TransferResponse;
import com.mackyd1.keel.service.TransferService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1/transfers")
public class TransferController {

	private final TransferService transferService;

	public TransferController(TransferService transferService) {
		this.transferService = transferService;
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public TransferResponse create(
			@RequestHeader("Idempotency-Key") String idempotencyKey,
			@Valid @RequestBody CreateTransferRequest request) {
		return transferService.create(request, idempotencyKey);
	}

	@GetMapping("/{transferId}")
	public TransferResponse get(@PathVariable UUID transferId) {
		return transferService.getMine(transferId);
	}
}
