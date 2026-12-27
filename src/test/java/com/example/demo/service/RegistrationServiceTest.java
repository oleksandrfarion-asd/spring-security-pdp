package com.example.demo.service;

import com.example.demo.dto.UserResponse;
import com.example.demo.entity.User;
import com.example.demo.enumeration.Role;
import com.example.demo.exception.RegistrationException;
import com.example.demo.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@Transactional
class RegistrationServiceTest {

	@Autowired
	private RegistrationService registrationService;
	@Autowired
	private UserRepository userRepository;
	@Autowired
	private PasswordEncoder passwordEncoder;

	@Test
	void registerCreatesUserWithUserRole() {
		UserResponse response = registrationService.register("oleh", "password123");

		assertEquals("oleh", response.username());
		assertEquals(Role.USER, response.role());
		assertEquals(Role.USER, userRepository.findById(response.id()).orElseThrow().getRole());
	}

	@Test
	void registerStoresPasswordHash() {
		registrationService.register("oleh", "password123");

		User saved = userRepository.findByUsername("oleh").orElseThrow();

		assertNotEquals("password123", saved.getPassword());
		assertTrue(passwordEncoder.matches("password123", saved.getPassword()));
	}

	@Test
	void registerRejectsTakenUsername() {
		registrationService.register("oleh", "password123");

		assertThrows(RegistrationException.class, () -> registrationService.register("oleh", "another123"));
	}
}
