package org.libertya.api.controller;

import lombok.RequiredArgsConstructor;
import org.libertya.api.exception.AuthException;
import org.libertya.api.exception.ModelException;
import org.libertya.api.security.JWTUtils;
import org.libertya.api.service.OprcSelectionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.HttpHeaders;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import javax.servlet.http.HttpServletRequest;
import java.sql.SQLException;
import java.util.Collections;

@RestController
@RequiredArgsConstructor
public class OprcController {
    private final OprcSelectionService service;
    private final JWTUtils jwt;
    private final HttpServletRequest request;

    @GetMapping("/v1.0/oprc/forms/{formId}/options")
    public ResponseEntity<?> options(@PathVariable int formId, @RequestParam(required = false) Integer orgId) throws SQLException {
        try {
            return ResponseEntity.ok(service.options(jwt.infoOf(request), formId, orgId));
        } catch (AuthException e) {
            return forbidden(e);
        }
    }

    @GetMapping("/v1.0/oprc/forms/{formId}/partners")
    public ResponseEntity<?> partners(@PathVariable int formId, @RequestParam(required = false) String search,
                                      @RequestParam(defaultValue = "1") int page) throws SQLException {
        if (page < 1) return ResponseEntity.badRequest().body(Collections.singletonMap("message", "Página inválida"));
        try {
            return ResponseEntity.ok(service.partners(jwt.infoOf(request), formId, search, page));
        } catch (AuthException e) {
            return forbidden(e);
        }
    }

    @PostMapping("/v1.0/oprc/forms/{formId}/preview")
    public ResponseEntity<?> preview(@PathVariable int formId, @RequestBody OprcSelectionService.PreviewRequest body) throws SQLException {
        try {
            return ResponseEntity.ok(service.preview(jwt.infoOf(request), formId, body));
        } catch (AuthException e) {
            return forbidden(e);
        } catch (ModelException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Collections.singletonMap("message", e.getMessage()));
        }
    }

    @PostMapping("/v1.0/oprc/forms/{formId}/issue")
    public ResponseEntity<?> issue(@PathVariable int formId, @RequestBody OprcSelectionService.IssueRequest body) throws SQLException {
        try {
            return ResponseEntity.status(HttpStatus.CREATED).body(service.issue(jwt.infoOf(request), formId, body));
        } catch (AuthException e) {
            return forbidden(e);
        } catch (ModelException e) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Collections.singletonMap("message", e.getMessage()));
        } catch (OprcSelectionService.IssueOutcomeUnknownException e) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Collections.singletonMap("message", e.getMessage()));
        }
    }

    @GetMapping("/v1.0/oprc/forms/{formId}/documents/{allocationId}/print")
    public ResponseEntity<?> print(@PathVariable int formId, @PathVariable int allocationId,
            @RequestParam(defaultValue = "false") boolean printRetentions) throws SQLException {
        try {
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .cacheControl(CacheControl.noStore())
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"comprobante-" + allocationId + ".pdf\"")
                    .body(service.print(jwt.infoOf(request), formId, allocationId, printRetentions));
        } catch (AuthException e) {
            return printError(HttpStatus.FORBIDDEN, e.getMessage());
        } catch (ModelException e) {
            return printError(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    @GetMapping("/v1.0/oprc/forms/{formId}/documents/{allocationId}/invoices/{invoiceId}/print")
    public ResponseEntity<?> printReceiptInvoice(@PathVariable int formId, @PathVariable int allocationId,
            @PathVariable int invoiceId) throws SQLException {
        try {
            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_PDF)
                    .cacheControl(CacheControl.noStore())
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"comprobante-" + invoiceId + ".pdf\"")
                    .body(service.printReceiptInvoice(jwt.infoOf(request), formId, allocationId, invoiceId));
        } catch (AuthException e) {
            return printError(HttpStatus.FORBIDDEN, e.getMessage());
        } catch (ModelException e) {
            return printError(HttpStatus.CONFLICT, e.getMessage());
        }
    }

    /** El PDF sólo corresponde a una respuesta exitosa; los errores conservan su JSON y estado HTTP. */
    private ResponseEntity<?> printError(HttpStatus status, String message) {
        return ResponseEntity.status(status).contentType(MediaType.APPLICATION_JSON)
                .cacheControl(CacheControl.noStore()).body(Collections.singletonMap("message", message));
    }

    private ResponseEntity<?> forbidden(AuthException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Collections.singletonMap("message", e.getMessage()));
    }
}
