package com.nexus.user;

import com.nexus.common.ApiException;
import com.nexus.user.AuthDtos.LoginRequest;
import com.nexus.user.AuthDtos.RegisterRequest;
import com.nexus.user.AuthDtos.TokenResponse;
import com.nexus.user.AuthDtos.UpdateAccountRequest;
import com.nexus.user.AuthDtos.UserResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
@Transactional
public class UserService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwords;
    private final JwtEncoder jwtEncoder;
    private final long expiryMinutes;

    public UserService(UserRepository users, RoleRepository roles, PasswordEncoder passwords,
                       JwtEncoder jwtEncoder, @Value("${nexus.jwt.expiry-minutes}") long expiryMinutes) {
        this.users = users;
        this.roles = roles;
        this.passwords = passwords;
        this.jwtEncoder = jwtEncoder;
        this.expiryMinutes = expiryMinutes;
    }

    public UserResponse register(RegisterRequest request) {
        return UserResponse.of(create(request.name(), request.email(), request.password(), "USER"));
    }

    public User create(String name, String email, String password, String roleName) {
        String normalised = email.strip().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(normalised)) throw ApiException.conflict("Email already registered");
        Role role = roles.findByName(roleName).orElseThrow();
        return users.save(new User(name, normalised, passwords.encode(password), role));
    }

    public TokenResponse login(LoginRequest request) {
        User user = users.findByEmail(request.email().strip().toLowerCase(Locale.ROOT))
                .filter(u -> u.isEnabled() && passwords.matches(request.password(), u.getPasswordHash()))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Wrong email or password"));
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .subject(String.valueOf(user.getId()))
                .issuedAt(now)
                .expiresAt(now.plusSeconds(expiryMinutes * 60))
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
        return new TokenResponse(token, UserResponse.of(user));
    }

    public UserResponse profile(Long userId) {
        return UserResponse.of(find(userId));
    }

    public UserResponse update(Long userId, UpdateAccountRequest request) {
        User user = find(userId);
        if (!passwords.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Current password is wrong");
        }
        user.setName(request.name());
        if (request.newPassword() != null) user.setPasswordHash(passwords.encode(request.newPassword()));
        return UserResponse.of(user);
    }

    public List<UserResponse> all() {
        return users.findAll().stream().map(UserResponse::of).toList();
    }

    public UserResponse setEnabled(Long adminId, Long userId, boolean enabled) {
        if (adminId.equals(userId)) throw ApiException.conflict("You cannot change your own account status");
        User user = find(userId);
        user.setEnabled(enabled);
        return UserResponse.of(user);
    }

    private User find(Long id) {
        return users.findById(id).orElseThrow(() -> ApiException.notFound("User"));
    }
}
