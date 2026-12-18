package com.workbench.rbac.repository;

import com.workbench.rbac.domain.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, Long> {
    List<Document> findByPublishedTrueOrderByCreatedAtDesc();
    List<Document> findAllByOrderByCreatedAtDesc();
}
