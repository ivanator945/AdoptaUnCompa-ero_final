package com.daw.adoptauncompanero.servicio.interfaces;

public interface OpenAiChatService {

    String generarRespuesta(
            String systemPrompt,
            String userPrompt
    );

    boolean disponible();
}