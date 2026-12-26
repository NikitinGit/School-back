package org.example.schoolback.dto;

import java.time.LocalDateTime;

public record ProjectCommentDTO(
        Long id,
        Long projectId,
        Long authorId,
        PersonName author,
        String text,
        LocalDateTime createdAt
) {
}
