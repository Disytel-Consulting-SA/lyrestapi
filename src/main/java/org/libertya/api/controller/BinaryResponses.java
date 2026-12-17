package org.libertya.api.controller;

import org.libertya.api.repository.BinaryContent;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import java.nio.charset.StandardCharsets;

/** Transporte HTTP reutilizable por adjuntos y campos binarios. */
public final class BinaryResponses {
    private BinaryResponses() {}

    public static ResponseEntity<byte[]> download(BinaryContent content) {
        String name = content.name == null ? "archivo" : content.name.replaceAll("[\\p{Cntrl}/\\\\]", "_");
        String fallback = name.replaceAll("[^a-zA-Z0-9._-]", "_");
        StringBuilder encoded = new StringBuilder();
        for (byte b : name.getBytes(StandardCharsets.UTF_8)) {
            int c = b & 0xff;
            if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z')
                    || (c >= '0' && c <= '9') || c == '.' || c == '-' || c == '_')
                encoded.append((char)c);
            else encoded.append(String.format("%%%02X", c));
        }
        return ResponseEntity.ok().contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header("Content-Disposition", "attachment; filename=\"" + fallback + "\"; filename*=UTF-8''" + encoded)
                .header("X-Content-Type-Options", "nosniff")
                .header("Cache-Control", "no-store")
                .body(content.data);
    }
}
