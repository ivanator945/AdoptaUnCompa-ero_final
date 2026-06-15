package com.daw.adoptauncompanero.servicio.interfaces;

import java.math.BigDecimal;
import java.util.List;

import com.stripe.exception.StripeException;
import com.stripe.model.Event;

public interface StripeService {

    String crearSesionCheckout(
            List<Long> productosIds,
            List<Integer> cantidades,
            String emailUsuario
    ) throws StripeException;

    String crearSesionDonacion(
            BigDecimal importe,
            String emailUsuario
    ) throws StripeException;

    String crearSuscripcion(
            BigDecimal importe,
            String frecuencia,
            String emailUsuario
    ) throws StripeException;

    Event construirEventoWebhook(
            String payload,
            String signatureHeader
    );
}