package org.libertya.api.controller;

import lombok.RequiredArgsConstructor;
import org.libertya.api.exception.AuthException;
import org.libertya.api.repository.FormOptionsRepository;
import org.libertya.api.security.JWTUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpServletRequest;
import java.sql.SQLException;
import java.util.Collections;

@RestController
@RequiredArgsConstructor
public class FormOptionsController {
    private final FormOptionsRepository repository;
    private final JWTUtils jwt;
    private final HttpServletRequest request;

    @GetMapping("/v1.0/forms/options")
    public ResponseEntity<?> retrieveFormOptions(@RequestParam(required = false) String language) throws SQLException {
        try {
            return ResponseEntity.ok(repository.retrieve(jwt.infoOf(request), language));
        } catch (AuthException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Collections.singletonMap("message", e.getMessage()));
        }
    }
}
