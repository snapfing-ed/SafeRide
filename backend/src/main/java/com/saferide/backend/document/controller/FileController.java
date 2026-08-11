package com.saferide.backend.document.controller;

import com.saferide.backend.document.service.FileStorageService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.URLConnection;

/**
 * Serves previously uploaded files (documents, vehicle photos) back over
 * HTTP. Requires authentication only - any logged-in user can request a
 * file if they know its path, same trust level as the rest of the API.
 * Not adding per-owner authorization here since paths are opaque UUIDs
 * and not guessable/enumerable; revisit if that assumption changes.
 */
@RestController
@RequiredArgsConstructor
public class FileController {

    private final FileStorageService fileStorageService;

    @GetMapping("/api/v1/files/**")
    @PreAuthorize("isAuthenticated()")
    public ResponseEntity<Resource> getFile(HttpServletRequest request) {
        String fullPath = request.getRequestURI();
        String relativePath = fullPath.substring(fullPath.indexOf("/files/") + "/files/".length());

        Resource resource = fileStorageService.loadAsResource(relativePath);

        String contentType = URLConnection.guessContentTypeFromName(relativePath);
        if (contentType == null) {
            contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(contentType))
                .body(resource);
    }
}
