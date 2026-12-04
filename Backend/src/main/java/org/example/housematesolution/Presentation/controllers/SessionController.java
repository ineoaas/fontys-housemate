package org.example.housematesolution.Presentation.controllers;

import jakarta.validation.Valid;
import org.example.housematesolution.Business.domain.User;
import org.example.housematesolution.Business.services.HouseService;
import org.example.housematesolution.Presentation.dtos.CreateSessionRequest;
import org.example.housematesolution.Presentation.dtos.UserResponse;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// Logging in is modelled as creating a session, so the URL names a resource instead of an action.
// There is no server-side session or token yet: the response is the logged-in user, which the frontend keeps.
@RestController
@RequestMapping("/sessions")
public class SessionController {

    private final HouseService houseService;

    public SessionController(HouseService houseService) {
        this.houseService = houseService;
    }

    // The join code goes in the body, not the URL, so it doesn't end up in server logs
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public UserResponse createSession(@Valid @RequestBody CreateSessionRequest request) {
        User user = houseService.login(request.email(), request.joinCode());
        return UserResponse.fromDomain(user);
    }
}
