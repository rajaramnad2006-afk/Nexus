package com.nexus.user;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/** Creates the first admin from ADMIN_EMAIL / ADMIN_PASSWORD, if given. */
@Component
public class AdminSeeder implements ApplicationRunner {
    private final UserService service;
    private final UserRepository users;
    private final String email;
    private final String password;

    public AdminSeeder(UserService service, UserRepository users,
                       @Value("${nexus.admin.email}") String email,
                       @Value("${nexus.admin.password}") String password) {
        this.service = service;
        this.users = users;
        this.email = email;
        this.password = password;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (email.isBlank() || password.length() < 8 || users.existsByEmail(email.toLowerCase())) return;
        service.create("Admin", email, password, "ADMIN");
    }
}
