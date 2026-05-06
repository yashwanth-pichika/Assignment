package com.assignment.coreapi.dto;

import com.assignment.coreapi.domain.AuthorType;
import jakarta.validation.constraints.NotNull;

public record LikePostRequest(
        @NotNull AuthorType actorType,
        @NotNull Long actorId
) {
}
