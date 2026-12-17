package org.libertya.api.controller;

import lombok.RequiredArgsConstructor;
import org.libertya.api.exception.AuthException;
import org.libertya.api.exception.ModelException;
import org.libertya.api.repository.AccountDialogRepository;
import org.libertya.api.security.JWTUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.libertya.api.stub.model.ValidCombination;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.Map;

/** Contrato de UI adicional, independiente del CRUD histórico de combinaciones. */
@Controller
@RequiredArgsConstructor
public class AccountDialogController {
    private final AccountDialogRepository repository;
    private final JWTUtils jwt;
    private final HttpServletRequest request;

    @GetMapping(value = "/v1.0/validcombinations/schema", produces = "application/json")
    public ResponseEntity<Map<String, Object>> retrieveAccountDialogSchema(
            @RequestParam(value = "schemaId", required = false) Integer schemaId,
            @RequestParam(value = "combinationId", required = false) Integer combinationId,
            @RequestParam(value = "language", required = false) String language) {
        try {
            return ResponseEntity.ok(repository.retrieve(jwt.infoOf(request), schemaId, combinationId, language));
        } catch (AuthException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Collections.<String, Object>singletonMap("message", e.getMessage()));
        } catch (ModelException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Collections.<String, Object>singletonMap("message", e.getMessage()));
        }
    }
    public static class ResolveRequest {
        public Integer schema_id;
        public Map<String, String> dimensions;
        public String alias;
    }

    @PostMapping(value = "/v1.0/validcombinations/resolve", consumes = "application/json", produces = "application/json")
    public ResponseEntity<?> resolveAccount(@RequestBody ResolveRequest body) {
        try {
            ValidCombination result = repository.resolve(jwt.infoOf(request), body.schema_id, body.dimensions, body.alias);
            return ResponseEntity.ok(result);
        } catch (AuthException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Collections.singletonMap("message", e.getMessage()));
        } catch (ModelException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Collections.singletonMap("message", e.getMessage()));
        }
    }
}
