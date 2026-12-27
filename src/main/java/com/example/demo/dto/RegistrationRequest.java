package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RegistrationRequest(
		@NotBlank
		@Size(min = 3, max = 30)
		String username,
		@NotBlank
		@Size(min = 8, max = 20)
		String password
) {
}
