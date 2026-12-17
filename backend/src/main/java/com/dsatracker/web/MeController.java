package com.dsatracker.web;

import com.dsatracker.user.User;
import com.dsatracker.user.UserRepository;
import com.dsatracker.web.Dtos.*;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Account", description = "Your profile and start date.")
@RestController
@RequestMapping("/api/me")
public class MeController {

    private final CurrentUser current;
    private final UserRepository users;

    public MeController(CurrentUser current, UserRepository users) {
        this.current = current;
        this.users = users;
    }

    @GetMapping
    public UserDto get(@AuthenticationPrincipal Long userId) {
        return toDto(current.load(userId));
    }

    @PutMapping
    public UserDto update(@AuthenticationPrincipal Long userId, @Valid @RequestBody UpdateMeRequest req) {
        User user = current.load(userId);
        user.setName(req.name().trim());
        user.setStartDate(req.startDate());
        return toDto(users.save(user));
    }

    static UserDto toDto(User u) {
        return new UserDto(u.getId(), u.getEmail(), u.getName(), u.getStartDate());
    }
}
