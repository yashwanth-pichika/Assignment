package com.assignment.coreapi.service;

import com.assignment.coreapi.domain.Bot;
import com.assignment.coreapi.domain.User;
import com.assignment.coreapi.dto.CreateBotRequest;
import com.assignment.coreapi.dto.CreateUserRequest;
import com.assignment.coreapi.exception.GuardrailViolationException;
import com.assignment.coreapi.repository.BotRepository;
import com.assignment.coreapi.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActorService {

    private final UserRepository userRepository;
    private final BotRepository botRepository;

    public ActorService(UserRepository userRepository, BotRepository botRepository) {
        this.userRepository = userRepository;
        this.botRepository = botRepository;
    }

    @Transactional
    public User createUser(CreateUserRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new GuardrailViolationException("Username already exists");
        }

        User user = new User();
        user.setUsername(request.username());
        user.setPremium(request.isPremium());
        return userRepository.save(user);
    }

    @Transactional
    public Bot createBot(CreateBotRequest request) {
        if (botRepository.existsByName(request.name())) {
            throw new GuardrailViolationException("Bot name already exists");
        }

        Bot bot = new Bot();
        bot.setName(request.name());
        bot.setPersonaDescription(request.personaDescription());
        return botRepository.save(bot);
    }
}
