package com.example.demo.service;

import com.example.demo.dto.CreateNoteRequest;
import com.example.demo.dto.NoteResponse;
import com.example.demo.entity.Note;
import com.example.demo.entity.User;
import com.example.demo.repository.NoteRepository;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NoteService {

	private final UserRepository userRepository;
	private final NoteRepository noteRepository;

	public NoteResponse createNote(String username, CreateNoteRequest request) {
		User owner = userRepository.findByUsername(username)
				.orElseThrow(() -> new UsernameNotFoundException("User not found: " + username));

		Note note = new Note();
		note.setOwner(owner);

		return save(note, request);
	}

	public List<NoteResponse> findAll(Authentication authentication) {
		List<Note> notes = isAdmin(authentication)
				? noteRepository.findAll()
				: noteRepository.findAllByOwnerUsername(authentication.getName());

		return notes.stream()
				.map(this::toResponse)
				.toList();
	}

	public NoteResponse findById(Integer id, Authentication authentication) {
		return toResponse(getAccessibleNote(id, authentication));
	}

	public NoteResponse update(Integer id, CreateNoteRequest request, Authentication authentication) {
		return save(getAccessibleNote(id, authentication), request);
	}

	public void delete(Integer id, Authentication authentication) {
		noteRepository.delete(getAccessibleNote(id, authentication));
	}

	private NoteResponse save(Note note, CreateNoteRequest request) {
		note.setTitle(request.title());
		note.setContent(request.content());

		return toResponse(noteRepository.save(note));
	}

	private Note getAccessibleNote(Integer id, Authentication authentication) {
		Note note = noteRepository.findById(id)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Note not found: " + id));

		if (!isAdmin(authentication) && !note.getOwner().getUsername().equals(authentication.getName())) {
			throw new AccessDeniedException("Note belongs to another user: " + id);
		}

		return note;
	}

	private boolean isAdmin(Authentication authentication) {
		return authentication.getAuthorities().stream()
				.anyMatch(authority -> "ROLE_ADMIN".equals(authority.getAuthority()));
	}

	private NoteResponse toResponse(Note note) {
		return new NoteResponse(note.getId(), note.getTitle(), note.getContent(), note.getOwner().getUsername());
	}
}
