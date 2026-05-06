package com.assignment.coreapi.dto;

import com.assignment.coreapi.domain.AuthorType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreatePostRequest(
        @NotNull AuthorType authorType,
        @NotNull Long authorId,
        @NotBlank String content
) {
}
