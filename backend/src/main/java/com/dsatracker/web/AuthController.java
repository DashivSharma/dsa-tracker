package com.dsatracker.web;

import com.dsatracker.security.JwtService;
import com.dsatracker.user.User;
import com.dsatracker.user.UserRepository;
import com.dsatracker.web.Dtos.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Auth", description = "Create an account or sign in. Both return a JWT.")
@SecurityRequirements // these two endpoints need no token
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    public static final LocalDate DEFAULT_START = LocalDate.of(2026, 12, 16);

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthController(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegisterRequest req) {
        String email = req.email().trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmail(email)) throw emailTaken();
        User user = new User(email, encoder.encode(req.password()), req.name().trim(),
                req.startDate() != null ? req.startDate() : DEFAULT_START);
        try {
            users.saveAndFlush(user);
        } catch (DataIntegrityViolationException e) {
            throw emailTaken(); // lost a race with another registration
        }
        return respond(user);
    }

    @PostMapping("/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest req) {
        User user = users.findByEmail(req.email().trim().toLowerCase(Locale.ROOT)).orElse(null);
        if (user == null || !encoder.matches(req.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "That email and password don't match. Check them and try again, or create an account.");
        }
        return respond(user);
    }

    private AuthResponse respond(User user) {
        return new AuthResponse(jwt.issue(user.getId()), MeController.toDto(user));
    }

    private static ApiException emailTaken() {
        return new ApiException(HttpStatus.CONFLICT, "An account with that email already exists. Sign in instead.");
    }
}
