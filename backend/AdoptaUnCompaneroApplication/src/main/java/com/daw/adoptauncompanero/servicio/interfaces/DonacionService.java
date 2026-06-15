package com.daw.adoptauncompanero.servicio.interfaces;

import java.util.List;

import org.springframework.security.core.Authentication;

import com.daw.adoptauncompanero.dtos.DonacionDTO;
import com.daw.adoptauncompanero.entities.DonacionEntity;

public interface DonacionService {

    DonacionEntity donar(
            DonacionDTO dto,
            Authentication auth
    );

    List<DonacionEntity> misDonaciones(
            Authentication auth
    );

    List<DonacionDTO> misDonacionesDto(
            Authentication auth
    );

    List<DonacionEntity> todas();
}