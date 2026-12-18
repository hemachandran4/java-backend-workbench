package com.workbench.rbac.controller;

import com.workbench.rbac.dto.CreateDocumentRequest;
import com.workbench.rbac.dto.DocumentResponse;
import com.workbench.rbac.dto.UpdateDocumentRequest;
import com.workbench.rbac.service.DocumentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Demonstrates fine-grained permission checks and hybrid RBAC + ownership checks.
 */
@RestController
@RequestMapping("/api/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('DOCUMENT_READ')")
    public List<DocumentResponse> list(Authentication authentication) {
        return documentService.listVisibleDocuments(authentication);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('DOCUMENT_READ')")
    public DocumentResponse getById(@PathVariable Long id, Authentication authentication) {
        return documentService.getDocument(id, authentication);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('DOCUMENT_WRITE')")
    public ResponseEntity<DocumentResponse> create(
            @Valid @RequestBody CreateDocumentRequest request,
            Authentication authentication
    ) {
        DocumentResponse created = documentService.createDocument(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * Hybrid RBAC + ownership rule:
     *   - ADMIN can update any document
     *   - EDITOR (with DOCUMENT_WRITE) can update only documents they own
     */
    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN') or (hasAuthority('DOCUMENT_WRITE') and @documentSecurity.isOwner(#id, authentication.name))")
    public DocumentResponse update(
            @PathVariable Long id,
            @Valid @RequestBody UpdateDocumentRequest request
    ) {
        return documentService.updateDocument(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('DOCUMENT_DELETE')")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        documentService.deleteDocument(id);
        return ResponseEntity.noContent().build();
    }
}
