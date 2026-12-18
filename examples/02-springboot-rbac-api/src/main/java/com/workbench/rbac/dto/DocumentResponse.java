package com.workbench.rbac.dto;

import com.workbench.rbac.domain.Document;

import java.time.Instant;

public record DocumentResponse(
        Long id,
        String title,
        String content,
        boolean published,
        String ownerUsername,
        Instant createdAt,
        Instant updatedAt
) {
    public static DocumentResponse from(Document document) {
        return new DocumentResponse(
                document.getId(),
                document.getTitle(),
                document.getContent(),
                document.isPublished(),
                document.getOwner().getUsername(),
                document.getCreatedAt(),
                document.getUpdatedAt()
        );
    }
}
