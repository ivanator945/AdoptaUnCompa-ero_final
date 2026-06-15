package com.daw.adoptauncompanero.controladores.rest;

import java.security.Principal;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.daw.adoptauncompanero.dtos.AsistenteMensajeRequest;
import com.daw.adoptauncompanero.dtos.AsistenteMensajeResponse;
import com.daw.adoptauncompanero.servicio.interfaces.AsistenteService;

@RestController
@RequestMapping("/api/asistente")
public class AsistenteRestController {

    private final AsistenteService asistenteService;

    public AsistenteRestController(AsistenteService asistenteService) {
        this.asistenteService = asistenteService;
    }

    @PostMapping("/mensaje")
    public ResponseEntity<AsistenteMensajeResponse> mensaje(
            @RequestBody AsistenteMensajeRequest request,
            Principal principal
    ) {
        if (principal == null) {
            return ResponseEntity.status(401).build();
        }

        return ResponseEntity.ok(
                asistenteService.procesarMensaje(
                        principal.getName(),
                        request
                )
        );
    }
}