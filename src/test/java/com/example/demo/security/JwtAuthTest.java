package com.example.demo.security;

import com.example.demo.entity.User;
import com.example.demo.enumeration.Role;
import com.example.demo.repository.UserRepository;
import com.example.demo.service.AuthService;
import com.example.demo.service.RegistrationService;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.convert.converter.Converter;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class JwtAuthTest {

	private static final String PROTECTED_UNMAPPED_PATH = "/protected-probe";

	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private RegistrationService registrationService;
	@Autowired
	private AuthService authService;
	@Autowired
	private UserRepository userRepository;
	@Autowired
	private JwtEncoder jwtEncoder;
	@Autowired
	private JwtDecoder jwtDecoder;
	@Autowired
	private JwtAuthenticationConverter jwtAuthenticationConverter;

	@BeforeEach
	void createUser() {
		registrationService.register("oleh", "password123");
	}

	@Test
	void loginReturnsToken() throws Exception {
		login("""
				{"username": "oleh", "password": "password123"}""")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").isNotEmpty());
	}

	@Test
	void loginRejectsWrongPassword() throws Exception {
		login("""
				{"username": "oleh", "password": "wrong-password"}""")
				.andExpect(status().isUnauthorized());
	}

	@Test
	void loginRejectsUnknownUser() throws Exception {
		login("""
				{"username": "nobody", "password": "password123"}""")
				.andExpect(status().isUnauthorized());
	}

	@Test
	void loginRejectsBlankFields() throws Exception {
		login("""
				{"username": "", "password": ""}""")
				.andExpect(status().isBadRequest());
	}

	@Test
	void tokenContainsSubjectRolesAndExpiry() {
		Jwt jwt = jwtDecoder.decode(authService.login("oleh", "password123").token());

		assertEquals("oleh", jwt.getSubject());
		assertEquals(List.of("USER"), jwt.getClaimAsStringList("roles"));
		assertTrue(jwt.getExpiresAt().isAfter(jwt.getIssuedAt()));
	}

	@Test
	void adminTokenContainsAdminRole() {
		User user = userRepository.findByUsername("oleh").orElseThrow();
		user.setRole(Role.ADMIN);
		userRepository.save(user);

		Jwt jwt = jwtDecoder.decode(authService.login("oleh", "password123").token());

		assertEquals(List.of("ADMIN"), jwt.getClaimAsStringList("roles"));
	}

	@Test
	void rolesClaimIsMappedToAuthorities() {
		Jwt jwt = jwtDecoder.decode(authService.login("oleh", "password123").token());
		Converter<Jwt, AbstractAuthenticationToken> converter = jwtAuthenticationConverter;

		List<String> authorities = converter.convert(jwt).getAuthorities().stream()
				.map(GrantedAuthority::getAuthority)
				.toList();

		assertTrue(authorities.contains("ROLE_USER"));
	}

	@Test
	void requestWithoutTokenIsUnauthorized() throws Exception {
		mockMvc.perform(get(PROTECTED_UNMAPPED_PATH))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void requestWithValidTokenPassesAuthentication() throws Exception {
		getWithToken(authService.login("oleh", "password123").token())
				.andExpect(status().isNotFound());
	}

	@Test
	void malformedTokenIsUnauthorized() throws Exception {
		getWithToken("not-a-jwt")
				.andExpect(status().isUnauthorized());
	}

	@Test
	void expiredTokenIsUnauthorized() throws Exception {
		Instant expiredAt = Instant.now().minus(5, ChronoUnit.MINUTES);

		getWithToken(token(jwtEncoder, expiredAt))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void tokenSignedWithAnotherKeyIsUnauthorized() throws Exception {
		RSAKey anotherKey = new RSAKeyGenerator(2048).generate();
		JwtEncoder anotherEncoder = new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(anotherKey)));

		getWithToken(token(anotherEncoder, Instant.now().plus(5, ChronoUnit.MINUTES)))
				.andExpect(status().isUnauthorized());
	}

	private String token(JwtEncoder encoder, Instant expiresAt) {
		JwtClaimsSet claims = JwtClaimsSet.builder()
				.subject("oleh")
				.claim("roles", List.of("USER"))
				.issuedAt(expiresAt.minus(15, ChronoUnit.MINUTES))
				.expiresAt(expiresAt)
				.build();
		return encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
	}

	private ResultActions login(String body) throws Exception {
		return mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(body));
	}

	private ResultActions getWithToken(String token) throws Exception {
		return mockMvc.perform(get(PROTECTED_UNMAPPED_PATH).header(HttpHeaders.AUTHORIZATION, "Bearer " + token));
	}
}
