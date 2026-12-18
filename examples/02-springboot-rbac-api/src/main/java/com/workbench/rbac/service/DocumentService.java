package com.workbench.rbac.service;

import com.workbench.rbac.domain.Document;
import com.workbench.rbac.domain.User;
import com.workbench.rbac.dto.CreateDocumentRequest;
import com.workbench.rbac.dto.DocumentResponse;
import com.workbench.rbac.dto.UpdateDocumentRequest;
import com.workbench.rbac.exception.ResourceNotFoundException;
import com.workbench.rbac.repository.DocumentRepository;
import com.workbench.rbac.repository.UserRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;

    public DocumentService(DocumentRepository documentRepository, UserRepository userRepository) {
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> listVisibleDocuments(Authentication authentication) {
        boolean canSeeDrafts = hasAuthority(authentication, "DOCUMENT_WRITE")
                || hasAuthority(authentication, "ROLE_ADMIN");

        List<Document> documents = canSeeDrafts
                ? documentRepository.findAllByOrderByCreatedAtDesc()
                : documentRepository.findByPublishedTrueOrderByCreatedAtDesc();

        return documents.stream()
                .map(DocumentResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public DocumentResponse getDocument(Long id, Authentication authentication) {
        Document document = findDocument(id);

        if (!document.isPublished()) {
            boolean isOwner = document.getOwner().getUsername().equals(authentication.getName());
            boolean canSeeDrafts = hasAuthority(authentication, "DOCUMENT_WRITE")
                    || hasAuthority(authentication, "ROLE_ADMIN");
            if (!isOwner && !canSeeDrafts) {
                throw new AccessDeniedException("Draft documents are restricted");
            }
        }

        return DocumentResponse.from(document);
    }

    @Transactional
    public DocumentResponse createDocument(CreateDocumentRequest request, String ownerUsername) {
        User owner = userRepository.findByUsername(ownerUsername)
                .orElseThrow(() -> new ResourceNotFoundException("User not found: " + ownerUsername));

        Document document = new Document(request.title(), request.content(), request.published(), owner);
        return DocumentResponse.from(documentRepository.save(document));
    }

    @Transactional
    public DocumentResponse updateDocument(Long id, UpdateDocumentRequest request) {
        Document document = findDocument(id);
        document.setTitle(request.title());
        document.setContent(request.content());
        document.setPublished(request.published());
        return DocumentResponse.from(documentRepository.save(document));
    }

    @Transactional
    public void deleteDocument(Long id) {
        Document document = findDocument(id);
        documentRepository.delete(document);
    }

    private Document findDocument(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Document not found: " + id));
    }

    private boolean hasAuthority(Authentication authentication, String authority) {
        return authentication.getAuthorities().stream()
                .anyMatch(granted -> granted.getAuthority().equals(authority));
    }
}
