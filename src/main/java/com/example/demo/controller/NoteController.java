package com.example.demo.controller;

import com.example.demo.dto.CreateNoteRequest;
import com.example.demo.dto.NoteResponse;
import com.example.demo.service.NoteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/notes")
@RequiredArgsConstructor
public class NoteController {

	private final NoteService noteService;

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public NoteResponse create(@Valid @RequestBody CreateNoteRequest request, Authentication authentication) {
		return noteService.createNote(authentication.getName(), request);
	}

	@GetMapping
	public List<NoteResponse> findAll(Authentication authentication) {
		return noteService.findAll(authentication);
	}

	@GetMapping("/{id}")
	public NoteResponse findById(@PathVariable Integer id, Authentication authentication) {
		return noteService.findById(id, authentication);
	}

	@PutMapping("/{id}")
	public NoteResponse update(@PathVariable Integer id, @Valid @RequestBody CreateNoteRequest request,
			Authentication authentication) {
		return noteService.update(id, request, authentication);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable Integer id, Authentication authentication) {
		noteService.delete(id, authentication);
	}
}
