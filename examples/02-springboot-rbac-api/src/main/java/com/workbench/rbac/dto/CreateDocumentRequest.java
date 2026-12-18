package com.workbench.rbac.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CreateDocumentRequest(
        @NotBlank @Size(max = 120) String title,
        @NotBlank @Size(max = 4000) String content,
        boolean published
) {}
