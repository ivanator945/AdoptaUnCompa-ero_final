package com.daw.adoptauncompanero.servicio.interfaces;

import com.daw.adoptauncompanero.entities.AnimalEntity;
import com.daw.adoptauncompanero.entities.UsuarioEntity;

public interface PdfService {

    byte[] generarPdfSolicitud(
            Integer idSolicitud
    );

    byte[] generarPdfSolicitud(
            UsuarioEntity usuario,
            AnimalEntity animal
    );
}