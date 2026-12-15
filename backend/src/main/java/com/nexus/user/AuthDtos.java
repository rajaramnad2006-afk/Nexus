package com.nexus.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class AuthDtos {
    private AuthDtos() { }

    public record RegisterRequest(@NotBlank @Size(max = 100) String name,
                                  @NotBlank @Email @Size(max = 190) String email,
                                  @NotBlank @Size(min = 8, max = 72) String password) { }

    public record LoginRequest(@NotBlank String email, @NotBlank @Size(max = 72) String password) { }

    public record UpdateAccountRequest(@NotBlank @Size(max = 100) String name,
                                       @NotBlank String currentPassword,
                                       @Size(min = 8, max = 72) String newPassword) { }

    public record UserResponse(Long id, String name, String email, String role, boolean enabled) {
        public static UserResponse of(User u) {
            return new UserResponse(u.getId(), u.getName(), u.getEmail(), u.getRole().getName(), u.isEnabled());
        }
    }

    public record TokenResponse(String token, UserResponse user) { }
}
