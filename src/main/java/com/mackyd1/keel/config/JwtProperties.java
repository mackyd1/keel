package com.mackyd1.keel.config;

import java.time.Duration;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class JwtProperties {

	private final String secret;
	private final Duration ttl;

	public JwtProperties(
			@Value("${keel.jwt.secret}") String secret,
			@Value("${keel.jwt.ttl}") Duration ttl) {
		this.secret = secret;
		this.ttl = ttl;
	}

	public String secret() {
		return secret;
	}

	public Duration ttl() {
		return ttl;
	}
}
