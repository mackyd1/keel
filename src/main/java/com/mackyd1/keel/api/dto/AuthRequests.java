package com.mackyd1.keel.api.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthRequests {

	private AuthRequests() {
	}

	public record RegisterRequest(
			@NotBlank @Email String email,
			@NotBlank @Size(min = 10, max = 72) String password) {
	}

	public record LoginRequest(
			@NotBlank @Email String email,
			@NotBlank String password) {
	}
}
