package com.workbench.rbac.security;

import com.workbench.rbac.repository.DocumentRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Custom authorization helper referenced from @PreAuthorize via SpEL:
 *   @PreAuthorize("hasRole('ADMIN') or (hasAuthority('DOCUMENT_WRITE') and @documentSecurity.isOwner(#id, authentication.name))")
 */
@Component("documentSecurity")
public class DocumentSecurity {

    private final DocumentRepository documentRepository;

    public DocumentSecurity(DocumentRepository documentRepository) {
        this.documentRepository = documentRepository;
    }

    @Transactional(readOnly = true)
    public boolean isOwner(Long documentId, String username) {
        return documentRepository.findById(documentId)
                .map(document -> document.getOwner().getUsername().equals(username))
                .orElse(false);
    }
}
