package com.assignment.coreapi.controller;

import com.assignment.coreapi.domain.Bot;
import com.assignment.coreapi.domain.User;
import com.assignment.coreapi.dto.CreateBotRequest;
import com.assignment.coreapi.dto.CreateUserRequest;
import com.assignment.coreapi.service.ActorService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ActorController {

    private final ActorService actorService;

    public ActorController(ActorService actorService) {
        this.actorService = actorService;
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public User createUser(@Valid @RequestBody CreateUserRequest request) {
        return actorService.createUser(request);
    }

    @PostMapping("/bots")
    @ResponseStatus(HttpStatus.CREATED)
    public Bot createBot(@Valid @RequestBody CreateBotRequest request) {
        return actorService.createBot(request);
    }
}
