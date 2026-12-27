package com.example.demo.dto;

import com.example.demo.enumeration.Role;

public record UserResponse(Integer id, String username, Role role) {
}
