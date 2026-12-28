package org.libertya.api.controller;

import lombok.RequiredArgsConstructor;
import org.libertya.api.exception.AuthException;
import org.libertya.api.exception.ModelException;
import org.libertya.api.exception.NotFoundException;
import org.libertya.api.repository.ZoomRepository;
import org.libertya.api.security.JWTUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import javax.servlet.http.HttpServletRequest;
import java.util.Collections;

@Controller
@RequiredArgsConstructor
public class ZoomController {
    private final ZoomRepository repository;
    private final JWTUtils jwt;
    private final HttpServletRequest request;

    @GetMapping(value = "/v1.0/windows/{windowId}/zoom", produces = "application/json")
    public ResponseEntity<?> resolveZoom(@PathVariable("windowId") int windowId,
            @RequestParam("tabId") int tabId, @RequestParam("recordId") int recordId,
            @RequestParam(value = "columnId", required = false) Integer columnId,
            @RequestParam(value = "browse", defaultValue = "false") boolean browse) {
        try {
            if (browse) {
                if (recordId != 0 || columnId != null) throw new ModelException("Modo mantenimiento de Zoom inválido");
                return ResponseEntity.ok(repository.resolveBrowse(jwt.infoOf(request), windowId, tabId));
            }
            return ResponseEntity.ok(repository.resolve(jwt.infoOf(request), windowId, tabId, recordId, columnId));
        } catch (AuthException | SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Collections.singletonMap("message", e.getMessage()));
        } catch (NotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Collections.singletonMap("message", e.getMessage()));
        } catch (ModelException | IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Collections.singletonMap("message", e.getMessage()));
        }
    }
    @GetMapping(value = "/v1.0/tables/{tableName}/zoom", produces = "application/json")
    public ResponseEntity<?> resolveTableZoom(@PathVariable("tableName") String tableName,
            @RequestParam("recordId") int recordId,
            @RequestParam(value = "isSOTrx", defaultValue = "true") boolean sales) {
        try {
            return ResponseEntity.ok(repository.resolveTableZoom(jwt.infoOf(request), tableName, recordId, sales));
        } catch (AuthException | SecurityException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Collections.singletonMap("message", e.getMessage()));
        } catch (NotFoundException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Collections.singletonMap("message", e.getMessage()));
        } catch (ModelException | IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Collections.singletonMap("message", e.getMessage()));
        }
    }
}
