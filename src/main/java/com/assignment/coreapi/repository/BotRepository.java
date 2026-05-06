package com.assignment.coreapi.repository;

import com.assignment.coreapi.domain.Bot;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BotRepository extends JpaRepository<Bot, Long> {
    boolean existsByName(String name);
}
