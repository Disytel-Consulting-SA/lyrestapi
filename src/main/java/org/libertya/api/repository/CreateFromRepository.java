package org.libertya.api.repository;

import org.libertya.api.common.UserInfo;
import org.libertya.api.exception.AuthException;
import org.libertya.api.exception.ModelException;
import org.libertya.api.exception.NotFoundException;
import org.openXpertya.model.MInOut;
import org.openXpertya.model.MInvoice;
import org.openXpertya.model.PO;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Map;
import java.util.Set;

/** Despacho de Crear Desde por la tabla autorizada de la pestaña destino. */
@Repository
public class CreateFromRepository extends CreateFromSupport {
    private final CreateFromShipmentRepository shipments;
    private final CreateFromInvoiceRepository invoices;

    public CreateFromRepository(WindowSchemaRepository schemas, WindowRecordRepository records,
            GenericRepository genericRepository, CreateFromShipmentRepository shipments,
            CreateFromInvoiceRepository invoices) {
        super(schemas, records, genericRepository);
        this.shipments = shipments;
        this.invoices = invoices;
    }

    public Map<String, Object> retrieve(UserInfo info, int tabId, int recordId,
            String source, String search, int limit, int page)
            throws AuthException, ModelException, NotFoundException {
        return retrieve(info, tabId, recordId, source, search, limit, page, null);
    }

    public Map<String, Object> retrieve(UserInfo info, int tabId, int recordId,
            String source, String search, int limit, int page, Integer sourceId)
            throws AuthException, ModelException, NotFoundException {
        if (limit < 1 || limit > 100 || page < 1)
            throw new ModelException("Paginación inválida");
        PO target = requireTarget(info, tabId, recordId);
        if (target instanceof MInvoice)
            return invoices.retrieve(info, (MInvoice) target, source, search, limit, page, sourceId);
        return shipments.retrieve(info, (MInOut) target, source, search, limit, page, sourceId);
    }

    public List<Map<String, Object>> retrieveLines(UserInfo info, int tabId, int recordId,
            String source, int sourceId) throws AuthException, ModelException, NotFoundException {
        if (sourceId <= 0) throw new ModelException("Identidad de origen inválida");
        PO target = requireTarget(info, tabId, recordId);
        if (target instanceof MInvoice)
            return invoices.retrieveLines(info, (MInvoice) target, source, sourceId);
        return shipments.retrieveLines(info, (MInOut) target, source, sourceId);
    }

    public Map<String, Object> create(UserInfo info, int tabId, int recordId, String source,
            Integer sourceId, Integer locatorId, List<Integer> lineIds)
            throws AuthException, ModelException, NotFoundException {
        if (sourceId == null || sourceId <= 0)
            throw new ModelException("Debe indicar el documento origen");
        Set<Integer> selectedIds = validateSelection(lineIds);
        PO target = requireTarget(info, tabId, recordId);
        if (target instanceof MInvoice)
            return invoices.create(info, tabId, (MInvoice) target, source, sourceId, selectedIds);
        return shipments.create(info, tabId, (MInOut) target, source, sourceId, locatorId, selectedIds);
    }
}
