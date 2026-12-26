package com.krickbuzz.auth;

import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class AuthController implements CommandLineRunner {

    public record Signup(String email, String password, String name) {}
    public record Login(String email, String password) {}

    private final UserRepository users;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();

    @Value("${ADMIN_EMAIL:}")
    private String adminEmail;

    @Value("${ADMIN_PASSWORD:}")
    private String adminPassword;

    public AuthController(UserRepository users) {
        this.users = users;
    }

    @PostMapping("/api/auth/signup")
    public Map<String, Object> signup(@RequestBody Signup req) {
        if (isBlank(req.email()) || isBlank(req.password()) || isBlank(req.name())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "All fields are required");
        }
        if (users.findByEmail(req.email()).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already used");
        }
        // role is always "fan" here: a client cannot choose to be admin
        return issueToken(create(req.email(), req.password(), req.name(), "fan"));
    }

    @PostMapping("/api/auth/login")
    public Map<String, Object> login(@RequestBody Login req) {
        User user = users.findByEmail(req.email())
                .filter(u -> req.password() != null
                        && encoder.matches(req.password(), u.passwordHash))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        return issueToken(user);
    }

    // Other controllers call this with the "Authorization" header
    public User requireUser(String header) {
        if (header == null || !header.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED);
        }
        return users.findByToken(header.substring(7))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
    }

    // Creates the admin account at startup from environment variables
    @Override
    public void run(String... args) {
        if (!adminEmail.isBlank() && !adminPassword.isBlank()
                && users.findByEmail(adminEmail).isEmpty()) {
            users.save(create(adminEmail, adminPassword, "Admin", "admin"));
        }
    }

    private User create(String email, String password, String name, String role) {
        User user = new User();
        user.email = email;
        user.passwordHash = encoder.encode(password);
        user.name = name;
        user.role = role;
        return users.save(user);
    }

    private Map<String, Object> issueToken(User user) {
        user.token = UUID.randomUUID().toString();
        users.save(user);
        return Map.of("token", user.token, "user", Map.of(
                "id", user.id, "email", user.email,
                "name", user.name, "role", user.role));
    }

    private boolean isBlank(String s) {
        return s == null || s.isBlank();
    }
}