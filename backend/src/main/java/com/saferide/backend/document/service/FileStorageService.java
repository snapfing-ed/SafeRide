package com.saferide.backend.document.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;

/**
 * Stores uploaded files on the local filesystem for MVP/development.
 *
 * To switch to S3 in production:
 *  1. Add the AWS SDK dependency to build.gradle
 *  2. Swap the implementation of store() to use AmazonS3.putObject()
 *  3. The rest of the codebase calls this service — no other changes needed.
 */
@Slf4j
@Service
public class FileStorageService {

    private static final Set<String> ALLOWED_TYPES = Set.of(
            "image/jpeg", "image/png", "image/webp", "application/pdf"
    );
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10 MB

    private final Path uploadRoot;

    public FileStorageService(@Value("${saferide.storage.upload-dir:uploads}") String uploadDir) {
        this.uploadRoot = Paths.get(uploadDir).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadRoot);
            log.info("File storage root: {}", this.uploadRoot);
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create upload directory: " + uploadRoot, e);
        }
    }

    /**
     * Persist a multipart file and return its stored path (relative to upload root).
     *
     * @param file      the uploaded file
     * @param subfolder e.g. "licenses", "permits" — used as a directory prefix
     * @return relative path stored in the Document record, e.g. "licenses/abc123.jpg"
     */
    public String store(MultipartFile file, String subfolder) {
        validateFile(file);

        String originalName = StringUtils.cleanPath(
                file.getOriginalFilename() != null ? file.getOriginalFilename() : "upload"
        );
        String extension = getExtension(originalName);
        String storedName = UUID.randomUUID() + (extension.isEmpty() ? "" : "." + extension);

        Path targetDir = this.uploadRoot.resolve(subfolder);
        try {
            Files.createDirectories(targetDir);
            Path targetPath = targetDir.resolve(storedName);
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
            log.info("Stored file: {}/{}", subfolder, storedName);
            return subfolder + "/" + storedName;
        } catch (IOException e) {
            throw new RuntimeException("Failed to store file: " + originalName, e);
        }
    }

    /** Delete a previously stored file (used on rejection cleanup or re-upload). */
    public void delete(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) return;
        try {
            Path target = this.uploadRoot.resolve(relativePath).normalize();
            // Prevent path-traversal attacks
            if (!target.startsWith(this.uploadRoot)) {
                log.warn("Path traversal attempt blocked: {}", relativePath);
                return;
            }
            Files.deleteIfExists(target);
            log.info("Deleted file: {}", relativePath);
        } catch (IOException e) {
            log.warn("Could not delete file {}: {}", relativePath, e.getMessage());
        }
    }

    /**
     * Load a previously stored file for serving over HTTP. Same
     * path-traversal guard as delete() - callers pass the relative path
     * stored on the entity (e.g. "vehicles/abc123.jpg"), never a raw
     * user-supplied path.
     */
    public Resource loadAsResource(String relativePath) {
        try {
            Path target = this.uploadRoot.resolve(relativePath).normalize();
            if (!target.startsWith(this.uploadRoot)) {
                throw new IllegalArgumentException("Invalid file path.");
            }
            if (!Files.exists(target)) {
                throw new com.saferide.backend.shared.exception.ResourceNotFoundException("File", relativePath);
            }
            return new UrlResource(target.toUri());
        } catch (MalformedURLException e) {
            throw new IllegalArgumentException("Invalid file path.");
        }
    }

    // ─── Helpers ───────────────────────────────────────────────────────────

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("File must not be empty.");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new IllegalArgumentException("File exceeds the maximum allowed size of 10 MB.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new IllegalArgumentException(
                    "Unsupported file type: " + contentType + ". Allowed: JPEG, PNG, WEBP, PDF."
            );
        }
    }

    private String getExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        return (dot >= 0 && dot < filename.length() - 1)
                ? filename.substring(dot + 1).toLowerCase()
                : "";
    }
}
