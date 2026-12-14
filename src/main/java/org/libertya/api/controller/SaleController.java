package org.libertya.api.controller;

import lombok.RequiredArgsConstructor;
import org.libertya.api.service.SaleService;
import org.libertya.api.stub.iface.SaleApi;
import org.libertya.api.stub.model.Sale;
import org.libertya.api.stub.model.SaleResult;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;

import javax.servlet.http.HttpServletRequest;

/**
 * Ventas de mostrador ya emitidas en otro sistema: pedido, factura y remito en una sola transaccion.
 *
 * Responde 200 tanto si crea la venta como si ya existia (created=false): un reintento no es un error.
 */
@Controller
@RequiredArgsConstructor
public class SaleController extends AbstractController implements SaleApi {

    private final HttpServletRequest request;

    private final SaleService service;

    @Override
    public ResponseEntity<SaleResult> addSale(Sale body) {
        return insertObjectAction(request, (info) -> service.register(info, body));
    }
}
