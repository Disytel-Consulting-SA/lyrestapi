package org.libertya.api.controller;

import lombok.RequiredArgsConstructor;
import org.libertya.api.exception.AuthException;
import org.libertya.api.exception.ModelException;
import org.libertya.api.exception.NotFoundException;
import org.libertya.api.repository.AttachmentRepository;
import org.libertya.api.repository.BinaryContent;
import org.libertya.api.security.JWTUtils;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import javax.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.List;
import org.springframework.web.multipart.MultipartFile;
import com.fasterxml.jackson.databind.ObjectMapper;

@Controller
@RequiredArgsConstructor
public class AttachmentController {
    private final AttachmentRepository repository;
    private final JWTUtils jwt;
    private final HttpServletRequest request;

    @GetMapping(value="/v1.0/attachments/{tableId}/{recordId}", produces="application/json")
    public ResponseEntity<?> list(@PathVariable("tableId") int tableId, @PathVariable("recordId") int recordId) {
        try {
            return ResponseEntity.ok().header("Cache-Control", "no-store")
                    .body(repository.list(jwt.infoOf(request), tableId, recordId));
        } catch (AuthException | SecurityException e) {
            return error(HttpStatus.FORBIDDEN, e.getMessage());
        } catch (NotFoundException e) {
            return error(HttpStatus.NOT_FOUND, e.getMessage());
        } catch (ModelException | IllegalArgumentException e) {
            return error(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    @GetMapping(value="/v1.0/attachments/{attachmentId}/entries/{index}")
    public ResponseEntity<?> content(@PathVariable("attachmentId") int attachmentId,
            @PathVariable("index") int index, @RequestParam("version") String version) {
        try {
            BinaryContent content = repository.read(jwt.infoOf(request), attachmentId, index, version);
            return BinaryResponses.download(content);
        } catch (AuthException | SecurityException e) {
            return error(HttpStatus.FORBIDDEN, e.getMessage());
        } catch (NotFoundException e) {
            return error(HttpStatus.NOT_FOUND, e.getMessage());
        } catch (ModelException | IllegalArgumentException e) {
            return error(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    @PostMapping(value="/v1.0/attachments/{tableId}/{recordId}/changes", consumes="multipart/form-data", produces="application/json")
    public ResponseEntity<?> changes(@PathVariable("tableId") int tableId, @PathVariable("recordId") int recordId,
            @RequestParam("changes") String changes, @RequestParam(value="files", required=false) List<MultipartFile> files) {
        try {
            AttachmentRepository.Changes body = new ObjectMapper().readValue(changes, AttachmentRepository.Changes.class);
            return ResponseEntity.ok(repository.apply(jwt.infoOf(request), tableId, recordId, body, files));
        } catch (AuthException | SecurityException e) {
            return error(HttpStatus.FORBIDDEN, e.getMessage());
        } catch (NotFoundException e) {
            return error(HttpStatus.NOT_FOUND, e.getMessage());
        } catch (ModelException | IllegalArgumentException | java.io.IOException e) {
            return error(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    private ResponseEntity<?> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
                .body(Collections.singletonMap("message", message));
    }
}
