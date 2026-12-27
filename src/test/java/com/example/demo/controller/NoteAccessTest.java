package com.example.demo.controller;

import com.example.demo.dto.CreateNoteRequest;
import com.example.demo.repository.NoteRepository;
import com.example.demo.service.NoteService;
import com.example.demo.service.RegistrationService;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.JwtRequestPostProcessor;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class NoteAccessTest {

	private static final String BODY = """
			{"title": "new title", "content": "new content"}""";

	@Autowired
	private MockMvc mockMvc;
	@Autowired
	private RegistrationService registrationService;
	@Autowired
	private NoteService noteService;
	@Autowired
	private NoteRepository noteRepository;

	private Integer olehNoteId;

	@BeforeEach
	void createData() {
		registrationService.register("oleh", "password123");
		registrationService.register("iryna", "password123");
		olehNoteId = noteService.createNote("oleh", new CreateNoteRequest("title", "content")).id();
	}

	@Test
	@WithMockUser(username = "oleh")
	void ownerReadsNote() throws Exception {
		mockMvc.perform(get("/notes/{id}", olehNoteId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.owner").value("oleh"));
	}

	@Test
	@WithMockUser(username = "oleh")
	void ownerCreatesNote() throws Exception {
		mockMvc.perform(post("/notes").contentType(MediaType.APPLICATION_JSON).content(BODY))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.owner").value("oleh"));
	}

	@Test
	@WithMockUser(username = "iryna")
	void userCannotReadForeignNote() throws Exception {
		mockMvc.perform(get("/notes/{id}", olehNoteId))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "iryna")
	void userCannotUpdateForeignNote() throws Exception {
		mockMvc.perform(put("/notes/{id}", olehNoteId).contentType(MediaType.APPLICATION_JSON).content(BODY))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "iryna")
	void userCannotDeleteForeignNote() throws Exception {
		mockMvc.perform(delete("/notes/{id}", olehNoteId))
				.andExpect(status().isForbidden());

		assertTrue(noteRepository.existsById(olehNoteId));
	}

	@Test
	void userSeesOnlyOwnNotes() throws Exception {
		mockMvc.perform(get("/notes").with(user("iryna")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void adminSeesAllNotes() throws Exception {
		mockMvc.perform(get("/notes").with(admin()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1));
	}

	@Test
	void adminUpdatesForeignNote() throws Exception {
		mockMvc.perform(put("/notes/{id}", olehNoteId).with(admin()).contentType(MediaType.APPLICATION_JSON).content(BODY))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.owner").value("oleh"));
	}

	@Test
	void adminDeletesForeignNote() throws Exception {
		mockMvc.perform(delete("/notes/{id}", olehNoteId).with(admin()))
				.andExpect(status().isNoContent());

		assertFalse(noteRepository.existsById(olehNoteId));
	}

	@Test
	void missingNoteIsNotFound() throws Exception {
		mockMvc.perform(get("/notes/{id}", Integer.MAX_VALUE).with(admin()))
				.andExpect(status().isNotFound());
	}

	@Test
	@WithMockUser(username = "oleh")
	void userCannotListUsers() throws Exception {
		mockMvc.perform(get("/admin/users"))
				.andExpect(status().isForbidden());
	}

	@Test
	@WithMockUser(username = "boss", roles = "ADMIN")
	void adminListsUsersWithoutPasswords() throws Exception {
		mockMvc.perform(get("/admin/users"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].password").doesNotExist());
	}

	@Test
	void registeredUserWorksWithRealToken() throws Exception {
		String credentials = """
				{"username": "taras-test", "password": "password123"}""";
		mockMvc.perform(post("/auth/register").contentType(MediaType.APPLICATION_JSON).content(credentials))
				.andExpect(status().isCreated());
		String loginResponse = mockMvc.perform(post("/auth/login").contentType(MediaType.APPLICATION_JSON).content(credentials))
				.andReturn()
				.getResponse()
				.getContentAsString();
		String token = JsonPath.read(loginResponse, "$.token");

		mockMvc.perform(post("/notes").header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
						.contentType(MediaType.APPLICATION_JSON).content(BODY))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.owner").value("taras-test"));
	}

	private JwtRequestPostProcessor user(String username) {
		return jwt().jwt(token -> token.subject(username)).authorities(new SimpleGrantedAuthority("ROLE_USER"));
	}

	private JwtRequestPostProcessor admin() {
		return jwt().jwt(token -> token.subject("boss")).authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
	}
}
