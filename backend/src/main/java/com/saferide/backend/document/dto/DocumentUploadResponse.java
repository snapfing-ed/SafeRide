package com.saferide.backend.document.dto;

import com.saferide.backend.document.model.Document;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.UUID;

@Getter
@Builder
public class DocumentUploadResponse {

    private UUID documentId;
    private String documentType;
    private String originalFileName;
    private String filePath;
    private String status;
    private Instant uploadedAt;

    public static DocumentUploadResponse from(Document doc) {
        return DocumentUploadResponse.builder()
                .documentId(doc.getId())
                .documentType(doc.getDocumentType().name())
                .originalFileName(doc.getOriginalFileName())
                .filePath(doc.getFilePath())
                .status(doc.getStatus().name())
                .uploadedAt(doc.getUploadedAt())
                .build();
    }
}
