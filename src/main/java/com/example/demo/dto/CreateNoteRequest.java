package com.example.demo.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateNoteRequest(
		@NotBlank
		@Size(min = 1, max = 50)
		String title,
		@NotBlank
		@Size(min = 1, max = 1000)
		String content
		) {
}
