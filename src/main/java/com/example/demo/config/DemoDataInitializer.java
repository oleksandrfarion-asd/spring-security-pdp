package com.example.demo.config;

import com.example.demo.dto.CreateNoteRequest;
import com.example.demo.service.NoteService;
import com.example.demo.service.RegistrationService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConditionalOnProperty(name = "app.demo-data", havingValue = "true", matchIfMissing = true)
@RequiredArgsConstructor
public class DemoDataInitializer implements ApplicationRunner {

	private static final String DEMO_PASSWORD = "password123";

	private final RegistrationService registrationService;
	private final NoteService noteService;

	@Override
	public void run(ApplicationArguments args) {
		for (String username : List.of("oleh", "iryna", "taras")) {
			registrationService.register(username, DEMO_PASSWORD);
			noteService.createNote(username, new CreateNoteRequest("Shopping list of " + username, "Milk, bread, coffee"));
			noteService.createNote(username, new CreateNoteRequest("Plan of " + username, "Prepare the walkthrough"));
		}
	}
}
