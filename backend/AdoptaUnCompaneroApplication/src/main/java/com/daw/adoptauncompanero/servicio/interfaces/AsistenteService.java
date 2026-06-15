package com.daw.adoptauncompanero.servicio.interfaces;

import com.daw.adoptauncompanero.dtos.AsistenteMensajeRequest;
import com.daw.adoptauncompanero.dtos.AsistenteMensajeResponse;

public interface AsistenteService {

    AsistenteMensajeResponse procesarMensaje(
            String emailUsuario,
            AsistenteMensajeRequest request
    );
}