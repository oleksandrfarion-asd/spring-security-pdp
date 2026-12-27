package com.example.demo.service;

import com.example.demo.dto.TokenResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuthService {

	private static final Integer TOKEN_TTL = 30;

	private final AuthenticationManager authenticationManager;
	private final JwtEncoder jwtEncoder;

	public TokenResponse login(String username, String password) {
		Authentication authentication = authenticationManager.authenticate(UsernamePasswordAuthenticationToken.unauthenticated(username, password));

		List<String> roles = authentication.getAuthorities().stream()
				.map(GrantedAuthority::getAuthority)
				.map(authority -> authority.replaceFirst("^ROLE_", ""))
				.toList();

		Instant now = Instant.now();
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.subject(authentication.getName())
				.claim("roles", roles)
				.issuedAt(now)
				.expiresAt(now.plus(TOKEN_TTL, ChronoUnit.MINUTES))
				.build();

		return new TokenResponse(jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue());
	}
}
