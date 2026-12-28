package org.libertya.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.libertya.api.service.OprcSelectionService;

import static org.junit.jupiter.api.Assertions.*;

/** Las credenciales de autorización sólo se admiten como entrada de issue. */
class AdditionalAuthorizationContractTest {
    private final ObjectMapper mapper = new ObjectMapper();

    @Test
    void credentialsAreAcceptedButNeverSerialized() throws Exception {
        String payload = "{\"expected_document_no\":\"OP10001\","
                + "\"authorization\":{\"username\":\"test-authorizer\",\"password\":\"test-secret\"}}";
        OprcSelectionService.IssueRequest request =
                mapper.readValue(payload, OprcSelectionService.IssueRequest.class);
        assertNotNull(request.authorization);
        assertEquals("test-authorizer", request.authorization.username);
        assertEquals("test-secret", request.authorization.password);
        String serialized = mapper.writeValueAsString(request);
        assertFalse(serialized.contains("authorization"));
        assertFalse(serialized.contains("test-secret"));
        assertFalse(request.toString().contains("test-secret"));
        assertFalse(request.authorization.toString().contains("test-secret"));
    }

    @Test
    void uniqueKeyDoesNotRequireUsernameInTheContract() throws Exception {
        OprcSelectionService.IssueRequest request = mapper.readValue(
                "{\"authorization\":{\"password\":\"test-key\"}}",
                OprcSelectionService.IssueRequest.class);
        assertNull(request.authorization.username);
        assertEquals("test-key", request.authorization.password);
    }
}
