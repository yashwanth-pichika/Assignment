package com.assignment.coreapi.dto;

import com.assignment.coreapi.domain.AuthorType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CreateCommentRequest(
        @NotNull AuthorType authorType,
        @NotNull Long authorId,
        @NotBlank String content,
        Long parentCommentId,
        @Max(20) Integer depthLevel
) {
}
