package org.libertya.api;

import org.junit.jupiter.api.Test;
import org.libertya.api.common.UserInfo;
import org.libertya.api.controller.OprcController;
import org.libertya.api.exception.AuthException;
import org.libertya.api.exception.ModelException;
import org.libertya.api.security.JWTUtils;
import org.libertya.api.service.OprcSelectionService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.test.web.servlet.MockMvc;

/** Pruebas de contrato de la impresión, sin CORE ni base de datos. */
class OprcPrintControllerTest {
    private final OprcSelectionService service = mock(OprcSelectionService.class);
    private final JWTUtils jwt = mock(JWTUtils.class);
    private final MockHttpServletRequest request = new MockHttpServletRequest();
    private final UserInfo info = mock(UserInfo.class);
    private final OprcController controller = new OprcController(service, jwt, request);

    @Test
    void returnsPdfWithoutIssuingAgain() throws Exception {
        byte[] pdf = new byte[]{'%', 'P', 'D', 'F', '-'};
        when(jwt.infoOf(request)).thenReturn(info);
        when(service.print(info, 12, 34, true)).thenReturn(pdf);
        ResponseEntity<?> response = controller.print(12, 34, true);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(MediaType.APPLICATION_PDF, response.getHeaders().getContentType());
        assertEquals("no-store", response.getHeaders().getCacheControl());
        assertSame(pdf, response.getBody());
        verify(service).print(info, 12, 34, true);
        verifyNoMoreInteractions(service);
    }

    @Test
    void returnsAdditionalPdfWithoutIssuingAgain() throws Exception {
        byte[] pdf = new byte[]{'%', 'P', 'D', 'F', '-'};
        when(jwt.infoOf(request)).thenReturn(info);
        when(service.printReceiptInvoice(info, 12, 34, 56)).thenReturn(pdf);
        ResponseEntity<?> response = controller.printReceiptInvoice(12, 34, 56);
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(MediaType.APPLICATION_PDF, response.getHeaders().getContentType());
        assertEquals("no-store", response.getHeaders().getCacheControl());
        assertSame(pdf, response.getBody());
        verify(service).printReceiptInvoice(info, 12, 34, 56);
        verifyNoMoreInteractions(service);
    }

    @Test
    void rejectsUnrelatedAdditionalDocument() throws Exception {
        when(jwt.infoOf(request)).thenReturn(info);
        when(service.printReceiptInvoice(info, 12, 34, 56)).thenThrow(new AuthException("No autorizado"));
        assertEquals(HttpStatus.FORBIDDEN, controller.printReceiptInvoice(12, 34, 56).getStatusCode());
        verify(service).printReceiptInvoice(info, 12, 34, 56);
        verifyNoMoreInteractions(service);
    }

    @Test
    void additionalPdfFailureDoesNotRepeatIssue() throws Exception {
        when(jwt.infoOf(request)).thenReturn(info);
        when(service.printReceiptInvoice(info, 12, 34, 56)).thenThrow(new ModelException("Sin reporte"));
        assertEquals(HttpStatus.CONFLICT, controller.printReceiptInvoice(12, 34, 56).getStatusCode());
        verify(service).printReceiptInvoice(info, 12, 34, 56);
        verifyNoMoreInteractions(service);
    }

    @Test
    void deniesUnauthorizedDocument() throws Exception {
        when(jwt.infoOf(request)).thenReturn(info);
        when(service.print(info, 12, 34, false)).thenThrow(new AuthException("No autorizado"));
        assertEquals(HttpStatus.FORBIDDEN, controller.print(12, 34, false).getStatusCode());
        verify(service).print(info, 12, 34, false);
        verifyNoMoreInteractions(service);
    }

    @Test
    void reportFailureIsNotAnIssueFailure() throws Exception {
        when(jwt.infoOf(request)).thenReturn(info);
        when(service.print(info, 12, 34, false)).thenThrow(new ModelException("Sin reporte"));
        assertEquals(HttpStatus.CONFLICT, controller.print(12, 34, false).getStatusCode());
        verify(service).print(info, 12, 34, false);
        verifyNoMoreInteractions(service);
    }

    @Test
    void pdfNegotiationPreservesConflictAndJsonMessage() throws Exception {
        when(jwt.infoOf(request)).thenReturn(info);
        when(service.print(info, 12, 34, false)).thenThrow(new ModelException("Sin reporte"));
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).build();
        mvc.perform(get("/v1.0/oprc/forms/12/documents/34/print").accept(MediaType.APPLICATION_PDF))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value("Sin reporte"));
        verify(service).print(info, 12, 34, false);
        verifyNoMoreInteractions(service);
    }

    @Test
    void additionalPdfNegotiationPreservesForbiddenAndJsonMessage() throws Exception {
        when(jwt.infoOf(request)).thenReturn(info);
        when(service.printReceiptInvoice(info, 12, 34, 56)).thenThrow(new AuthException("No autorizado"));
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).build();
        mvc.perform(get("/v1.0/oprc/forms/12/documents/34/invoices/56/print")
                        .accept(MediaType.APPLICATION_PDF, MediaType.APPLICATION_JSON))
                .andExpect(status().isForbidden())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value("No autorizado"));
        verify(service).printReceiptInvoice(info, 12, 34, 56);
        verifyNoMoreInteractions(service);
    }

    @Test
    void pdfNegotiationReturnsBinaryOnSuccess() throws Exception {
        byte[] pdf = new byte[]{'%', 'P', 'D', 'F', '-'};
        when(jwt.infoOf(request)).thenReturn(info);
        when(service.print(info, 12, 34, false)).thenReturn(pdf);
        MockMvc mvc = MockMvcBuilders.standaloneSetup(controller).build();
        mvc.perform(get("/v1.0/oprc/forms/12/documents/34/print")
                        .accept(MediaType.APPLICATION_PDF, MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andExpect(content().bytes(pdf));
        verify(service).print(info, 12, 34, false);
        verifyNoMoreInteractions(service);
    }
}
