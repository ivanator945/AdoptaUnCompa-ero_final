package com.daw.adoptauncompanero.repositorios;

import java.util.Optional; // <--- Esta es la que te falta

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.daw.adoptauncompanero.entities.DocumentoAdopcionEntity;

@Repository
public interface DocumentoAdopcionRepository extends JpaRepository<DocumentoAdopcionEntity, Long> {

    /**
     * Busca un documento de adopción basado en el ID de la solicitud.
     * Spring JPA derivará la consulta automáticamente.
     */
    Optional<DocumentoAdopcionEntity> findBySolicitudIdSolicitud(Integer idSolicitud);

}