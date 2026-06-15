package com.daw.adoptauncompanero.servicio.interfaces;



public interface PaymentEventService {

    boolean eventoYaProcesado(String stripeEventId);

    void registrarEvento(String stripeEventId, String tipoEvento);
}