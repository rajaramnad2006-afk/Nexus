package com.nexus.config;

import com.nexus.user.UserRepository;
import com.nimbusds.jose.jwk.source.ImmutableSecret;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    SecurityFilterChain filterChain(HttpSecurity http,
                                    UserRepository users,
                                    @Value("${nexus.metrics-public}") boolean metricsPublic) throws Exception {
        List<String> open = new ArrayList<>(List.of(
                "/", "/index.html", "/assets/**", "/favicon.ico", "/ws",
                "/api/auth/register", "/api/auth/login", "/actuator/health", "/error"));
        if (metricsPublic) open.add("/actuator/prometheus");

        http.csrf(csrf -> csrf.disable())   // stateless API: the token is sent in a header, not a cookie
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                    .requestMatchers(open.toArray(String[]::new)).permitAll()
                    .requestMatchers("/api/admin/**", "/actuator/**").hasRole("ADMIN")
                    .anyRequest().authenticated())
            .oauth2ResourceServer(o -> o.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtConverter(users))));
        return http.build();
    }

    /** Reads role and enabled flag from the database, so a disabled user is locked out at once. */
    private Converter<Jwt, AbstractAuthenticationToken> jwtConverter(UserRepository users) {
        return jwt -> {
            var user = users.findById(Long.valueOf(jwt.getSubject()))
                    .filter(u -> u.isEnabled())
                    .orElseThrow(() -> new InvalidBearerTokenException("Account is not active"));
            return new JwtAuthenticationToken(jwt,
                    List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().getName())));
        };
    }

    @Bean
    SecretKey jwtKey(@Value("${nexus.jwt.secret}") String secret) {
        byte[] bytes;
        if (secret.isBlank()) {
            LoggerFactory.getLogger(SecurityConfig.class)
                    .warn("JWT_SECRET is not set: using a random key, logins expire on restart");
            bytes = new byte[32];
            new SecureRandom().nextBytes(bytes);
        } else {
            bytes = secret.getBytes(StandardCharsets.UTF_8);
            if (bytes.length < 32) throw new IllegalStateException("JWT_SECRET must be at least 32 characters");
        }
        return new SecretKeySpec(bytes, "HmacSHA256");
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey key) {
        return NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
