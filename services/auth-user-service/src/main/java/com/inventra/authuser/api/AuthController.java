package com.inventra.authuser.api;

import com.inventra.authuser.entity.Role;
import com.inventra.authuser.entity.RoleName;
import com.inventra.authuser.entity.User;
import com.inventra.authuser.repository.RoleRepository;
import com.inventra.authuser.repository.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;

import static com.inventra.authuser.api.AuthDtos.*;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private static final long TOKEN_SECONDS = 3_600;
    private final UserRepository users;
    private final RoleRepository roles;
    private final PasswordEncoder passwords;
    private final SecretKey jwtKey;

    public AuthController(UserRepository users, RoleRepository roles, PasswordEncoder passwords,
                          @Value("${jwt.secret}") String secret) {
        this.users = users; this.roles = roles; this.passwords = passwords;
        this.jwtKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        String email = request.email().strip().toLowerCase();
        if (users.existsByEmail(email)) throw new ResponseStatusException(HttpStatus.CONFLICT, "Email is already registered");
        Role role = roles.findByName(RoleName.ROLE_STAFF)
                .orElseThrow(() -> new IllegalStateException("Staff role is not initialized"));
        User user = users.save(new User(email, passwords.encode(request.password()), request.fullName().strip(), role));
        return token(user);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        User user = users.findByEmail(request.email().strip().toLowerCase())
                .filter(User::isActive)
                .filter(existing -> passwords.matches(request.password(), existing.getPasswordHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        return token(user);
    }

    private AuthResponse token(User user) {
        Instant now = Instant.now();
        String role = user.getRole().getName().name();
        String value = Jwts.builder().subject(user.getEmail()).claim("role", role)
                .issuedAt(Date.from(now)).expiration(Date.from(now.plusSeconds(TOKEN_SECONDS)))
                .signWith(jwtKey).compact();
        return new AuthResponse(value, "Bearer", TOKEN_SECONDS, user.getEmail(), user.getFullName(), role);
    }
}
