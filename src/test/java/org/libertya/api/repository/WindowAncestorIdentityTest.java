package org.libertya.api.repository;

import org.junit.jupiter.api.Test;
import org.libertya.api.exception.ModelException;
import org.libertya.api.stub.model.GenericRecord;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WindowAncestorIdentityTest {
    private GenericRecord identity() {
        GenericRecord record = new GenericRecord();
        record.put("C_Order_ID", 1014391);
        return record;
    }

    @Test
    void acceptsExactDecimalTabIdentities() throws ModelException {
        GenericRecord record = identity();
        assertEquals(Collections.singletonMap(296, record),
                WindowRecordRepository.parseAncestorIdentities(Collections.singletonMap("296", record)));
    }

    @Test
    void rejectsMalformedAndOutOfRangeTabIds() {
        for (String key : new String[]{"0", "-1", "0296", "C_Order", "2147483648"}) {
            assertThrows(ModelException.class, () ->
                    WindowRecordRepository.parseAncestorIdentities(Collections.singletonMap(key, identity())));
        }
    }

    @Test
    void rejectsMissingIdentity() {
        Map<String, GenericRecord> source = new HashMap<>();
        source.put("296", new GenericRecord());
        assertThrows(ModelException.class, () -> WindowRecordRepository.parseAncestorIdentities(source));
        assertThrows(ModelException.class, () -> WindowRecordRepository.parseAncestorIdentities(null));
    }
}
