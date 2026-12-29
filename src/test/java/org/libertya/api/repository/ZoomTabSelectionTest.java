package org.libertya.api.repository;

import org.junit.jupiter.api.Test;
import org.libertya.api.stub.model.WindowSchema;
import org.libertya.api.stub.model.WindowSchemaTab;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class ZoomTabSelectionTest {
    @Test
    void selectsFirstMatchingVisibleTabInDictionaryOrder() {
        WindowSchemaTab other = new WindowSchemaTab().tablename("AD_Org").seqno(10);
        WindowSchemaTab first = new WindowSchemaTab().tablename("C_BPartner").seqno(20);
        WindowSchemaTab repeated = new WindowSchemaTab().tablename("C_BPartner").seqno(30);
        WindowSchema schema = new WindowSchema().tabs(Arrays.asList(other, first, repeated));
        assertSame(first, ZoomRepository.firstMatchingTab(schema, "c_bpartner"));
        assertSame(other, ZoomRepository.firstMatchingTab(schema, "AD_Org"));
        assertNull(ZoomRepository.firstMatchingTab(schema, "C_Currency"));
    }
}
