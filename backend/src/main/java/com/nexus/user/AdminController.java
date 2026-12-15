package com.nexus.user;

import com.nexus.user.AuthDtos.UserResponse;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/users")
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final UserService service;

    public AdminController(UserService service) { this.service = service; }

    @GetMapping
    List<UserResponse> all() {
        return service.all();
    }

    @PatchMapping("/{id}")
    UserResponse setEnabled(@AuthenticationPrincipal Jwt jwt, @PathVariable("id") Long id,
                            @RequestParam("enabled") boolean enabled) {
        return service.setEnabled(Long.valueOf(jwt.getSubject()), id, enabled);
    }
}
