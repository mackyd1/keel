package com.mackyd1.keel.service;

import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import com.mackyd1.keel.api.ApiException;

@Component
public class CurrentUser {

	public UUID id() {
		Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
		if (authentication == null || !(authentication.getPrincipal() instanceof Jwt jwt)) {
			throw ApiException.unauthorized("Authentication required");
		}
		return UUID.fromString(jwt.getSubject());
	}
}
