package com.example.demo.controller;

import com.example.demo.entity.User;
import com.example.demo.enumeration.Role;
import com.example.demo.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthControllerTest {

	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private UserRepository userRepository;
	@Autowired
	private PasswordEncoder passwordEncoder;

	@Test
	void registerReturnsCreatedUserWithoutPassword() throws Exception {
		register("""
				{"username": "oleh", "password": "password123"}""")
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.username").value("oleh"))
				.andExpect(jsonPath("$.role").value("USER"))
				.andExpect(jsonPath("$.password").doesNotExist());
	}

	@Test
	void registerStoresSubmittedPassword() throws Exception {
		register("""
				{"username": "oleh", "password": "password123"}""");

		User saved = userRepository.findByUsername("oleh").orElseThrow();

		assertTrue(passwordEncoder.matches("password123", saved.getPassword()));
	}

	@Test
	void registerIgnoresRequestedRole() throws Exception {
		register("""
				{"username": "oleh", "password": "password123", "role": "ADMIN"}""")
				.andExpect(status().isCreated());

		assertEquals(Role.USER, userRepository.findByUsername("oleh").orElseThrow().getRole());
	}

	@Test
	void registerRejectsShortPassword() throws Exception {
		register("""
				{"username": "oleh", "password": "short"}""")
				.andExpect(status().isBadRequest());
	}

	@Test
	void registerRejectsTakenUsername() throws Exception {
		String body = """
				{"username": "oleh", "password": "password123"}""";
		register(body).andExpect(status().isCreated());

		register(body).andExpect(status().isConflict());
	}

	private ResultActions register(String body) throws Exception {
		return mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content(body));
	}
}
