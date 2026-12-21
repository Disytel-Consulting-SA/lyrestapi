package org.libertya.api.controller;

import lombok.RequiredArgsConstructor;
import com.fasterxml.jackson.annotation.JsonProperty;
import org.libertya.api.exception.AuthException;
import org.libertya.api.exception.ModelException;
import org.libertya.api.exception.NotFoundException;
import org.libertya.api.repository.CreateFromRepository;
import org.libertya.api.security.JWTUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.List;

@Controller
@RequiredArgsConstructor
public class CreateFromController {
    private final CreateFromRepository repository;
    private final JWTUtils jwt;
    private final HttpServletRequest request;

    @GetMapping(value = "/v1.0/createfrom/{tabId}/{recordId}", produces = "application/json")
    public ResponseEntity<?> retrieve(@PathVariable("tabId") int tabId,
            @PathVariable("recordId") int recordId,
            @RequestParam(value = "source", required = false) String source,
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "limit", defaultValue = "50") int limit,
            @RequestParam(value = "page", defaultValue = "1") int page,
            @RequestParam(value = "sourceId", required = false) Integer sourceId) {
        try {
            return ResponseEntity.ok(repository.retrieve(jwt.infoOf(request), tabId, recordId, source, search, limit, page, sourceId));
        } catch (AuthException | SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Collections.singletonMap("message", e.getMessage()));
        } catch (NotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Collections.singletonMap("message", e.getMessage()));
        } catch (ModelException | IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Collections.singletonMap("message", e.getMessage()));
        }
    }

    @GetMapping(value = "/v1.0/createfrom/{tabId}/{recordId}/lines", produces = "application/json")
    public ResponseEntity<?> retrieveLines(@PathVariable("tabId") int tabId,
            @PathVariable("recordId") int recordId,
            @RequestParam("source") String source,
            @RequestParam("sourceId") int sourceId) {
        try {
            return ResponseEntity.ok(repository.retrieveLines(jwt.infoOf(request), tabId, recordId, source, sourceId));
        } catch (AuthException | SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Collections.singletonMap("message", e.getMessage()));
        } catch (NotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Collections.singletonMap("message", e.getMessage()));
        } catch (ModelException | IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Collections.singletonMap("message", e.getMessage()));
        }
    }

    public static class CreateRequest {
        public String source;
        @JsonProperty("source_id")
        public Integer sourceId;
        @JsonProperty("locator_id")
        public Integer locatorId;
        @JsonProperty("line_ids")
        public List<Integer> lineIds;
    }

    @PostMapping(value = "/v1.0/createfrom/{tabId}/{recordId}",
            consumes = "application/json", produces = "application/json")
    public ResponseEntity<?> create(@PathVariable("tabId") int tabId,
            @PathVariable("recordId") int recordId, @RequestBody CreateRequest body) {
        try {
            if (body == null) throw new ModelException("Debe indicar la selección");
            return ResponseEntity.ok(repository.create(jwt.infoOf(request), tabId, recordId,
                    body.source, body.sourceId, body.locatorId, body.lineIds));
        } catch (AuthException | SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Collections.singletonMap("message", e.getMessage()));
        } catch (NotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Collections.singletonMap("message", e.getMessage()));
        } catch (ModelException | IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Collections.singletonMap("message", e.getMessage()));
        }
    }
}
