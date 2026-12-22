package com.mackyd1.keel.service;

import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mackyd1.keel.api.ApiException;
import com.mackyd1.keel.config.JwtProperties;
import com.mackyd1.keel.domain.AppUser;
import com.mackyd1.keel.repo.AppUserRepository;

@Service
public class AuthService {

	private final AppUserRepository users;
	private final PasswordEncoder passwordEncoder;
	private final JwtEncoder jwtEncoder;
	private final JwtProperties jwtProperties;

	public AuthService(
			AppUserRepository users,
			PasswordEncoder passwordEncoder,
			JwtEncoder jwtEncoder,
			JwtProperties jwtProperties) {
		this.users = users;
		this.passwordEncoder = passwordEncoder;
		this.jwtEncoder = jwtEncoder;
		this.jwtProperties = jwtProperties;
	}

	@Transactional
	public TokenResponse register(String email, String password) {
		String normalized = normalizeEmail(email);
		if (users.existsByEmailIgnoreCase(normalized)) {
			throw ApiException.conflict("email_taken", "An account with that email already exists");
		}
		AppUser user = users.save(new AppUser(
				UUID.randomUUID(),
				normalized,
				passwordEncoder.encode(password),
				Instant.now()));
		return issue(user);
	}

	@Transactional(readOnly = true)
	public TokenResponse login(String email, String password) {
		AppUser user = users.findByEmailIgnoreCase(normalizeEmail(email))
				.orElseThrow(() -> ApiException.unauthorized("Invalid email or password"));
		if (!passwordEncoder.matches(password, user.getPasswordHash())) {
			throw ApiException.unauthorized("Invalid email or password");
		}
		return issue(user);
	}

	private TokenResponse issue(AppUser user) {
		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.issuer("keel")
				.issuedAt(now)
				.expiresAt(now.plus(jwtProperties.ttl()))
				.subject(user.getId().toString())
				.claim("email", user.getEmail())
				.build();
		JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
		String token = jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
		return new TokenResponse(token, "Bearer", jwtProperties.ttl().toSeconds(), user.getId(), user.getEmail());
	}

	private static String normalizeEmail(String email) {
		return email.trim().toLowerCase(Locale.ROOT);
	}

	public record TokenResponse(String accessToken, String tokenType, long expiresIn, UUID userId, String email) {
	}
}
