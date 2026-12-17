package org.libertya.api.controller;

import lombok.RequiredArgsConstructor;
import org.libertya.api.exception.*;
import org.libertya.api.repository.BinaryFieldRepository;
import org.libertya.api.security.JWTUtils;
import org.springframework.http.*;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import javax.servlet.http.HttpServletRequest;
import java.util.Collections;

@Controller
@RequiredArgsConstructor
public class BinaryFieldController {
    private final BinaryFieldRepository repository;
    private final JWTUtils jwt;
    private final HttpServletRequest request;

    @GetMapping(value="/v1.0/binaryfields/{tableId}/{recordId}/{columnId}", produces="application/json")
    public ResponseEntity<?> describe(@PathVariable("tableId") int tableId,
            @PathVariable("recordId") int recordId, @PathVariable("columnId") int columnId) {
        return execute(() -> ResponseEntity.ok().header("Cache-Control", "no-store")
                .body(repository.describe(jwt.infoOf(request), tableId, recordId, columnId)));
    }

    @GetMapping(value="/v1.0/binaryfields/{tableId}/{recordId}/{columnId}/content")
    public ResponseEntity<?> content(@PathVariable("tableId") int tableId,
            @PathVariable("recordId") int recordId, @PathVariable("columnId") int columnId) {
        return execute(() -> BinaryResponses.download(repository.read(jwt.infoOf(request), tableId, recordId, columnId)));
    }

    private interface Work {
        ResponseEntity<?> run() throws AuthException, ModelException, NotFoundException;
    }
    private ResponseEntity<?> execute(Work work) {
        try { return work.run(); }
        catch (AuthException | SecurityException e) { return error(HttpStatus.FORBIDDEN, e.getMessage()); }
        catch (NotFoundException e) { return error(HttpStatus.NOT_FOUND, e.getMessage()); }
        catch (ModelException | IllegalArgumentException e) { return error(HttpStatus.CONFLICT, e.getMessage()); }
    }
    private ResponseEntity<?> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
                .body(Collections.singletonMap("message", message));
    }
}
