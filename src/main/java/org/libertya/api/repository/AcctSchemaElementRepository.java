package org.libertya.api.repository;

import org.libertya.api.stub.model.AcctSchemaElement;
import org.openXpertya.model.X_C_AcctSchema_Element;
import org.springframework.stereotype.Repository;

@Repository
public class AcctSchemaElementRepository extends AbstractRepository {

    public AcctSchemaElementRepository() {
        tableName = X_C_AcctSchema_Element.Table_Name;
        iface = AcctSchemaElement::new;
    }
}
