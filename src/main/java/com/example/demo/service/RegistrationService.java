package com.example.demo.service;

import com.example.demo.dto.UserResponse;
import com.example.demo.entity.User;
import com.example.demo.enumeration.Role;
import com.example.demo.exception.RegistrationException;
import com.example.demo.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class RegistrationService {

	private final UserRepository userRepository;
	private final PasswordEncoder passwordEncoder;

	public UserResponse register(String username, String password) {
		userRepository.findByUsername(username).ifPresent(
				user -> {
					throw new RegistrationException("User with username %s already exists".formatted(user.getUsername()));
				});

		User newUser = new User();
		newUser.setUsername(username);
		newUser.setPassword(passwordEncoder.encode(password));
		newUser.setRole(Role.USER);

		return mapToResponse(userRepository.save(newUser));
	}

	private UserResponse mapToResponse(User user) {
		return new UserResponse(user.getId(), user.getUsername(), user.getRole());
	}
}
