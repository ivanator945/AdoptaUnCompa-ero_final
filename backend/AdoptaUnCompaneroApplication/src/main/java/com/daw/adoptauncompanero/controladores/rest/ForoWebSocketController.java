package com.daw.adoptauncompanero.controladores.rest;

import java.security.Principal;
import java.util.Map;

import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Controller;

@Controller
public class ForoWebSocketController {

    private final SimpMessagingTemplate messagingTemplate;

    public ForoWebSocketController(
            SimpMessagingTemplate messagingTemplate
    ) {
        this.messagingTemplate = messagingTemplate;
    }

    @MessageMapping("/foro/escribiendo")
    public void escribiendo(
            Map<String, Object> body,
            Principal principal
    ) {
        String sala = String.valueOf(body.getOrDefault("sala", "GENERAL"));
        String nombre = String.valueOf(body.getOrDefault("nombre", "Alguien"));
        Object destino = body.get("idDestinatario");

        Map<String, Object> evento = Map.of(
                "sala", sala,
                "nombre", nombre,
                "idDestinatario", destino == null ? "" : destino.toString(),
                "privado", destino != null
        );

        if (destino != null) {
            messagingTemplate.convertAndSend(
                    "/topic/foro/escribiendo/" + destino,
                    evento
            );
        } else {
            messagingTemplate.convertAndSend(
                    "/topic/foro/escribiendo",
                    evento
            );
        }
    }
}
