package com.daw.adoptauncompanero.servicio.impl;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daw.adoptauncompanero.dtos.DonacionDTO;
import com.daw.adoptauncompanero.entities.DonacionEntity;
import com.daw.adoptauncompanero.entities.UsuarioEntity;
import com.daw.adoptauncompanero.repositorios.DonacionRepository;
import com.daw.adoptauncompanero.repositorios.UsuarioRepository;
import com.daw.adoptauncompanero.servicio.interfaces.DonacionService;

@Service
public class DonacionServiceImpl implements DonacionService {

    private final DonacionRepository donacionRepository;
    private final UsuarioRepository usuarioRepository;
    private final DonacionPdfService donacionPdfService;
    private final EmailServiceImpl emailService;

    public DonacionServiceImpl(
            DonacionRepository donacionRepository,
            UsuarioRepository usuarioRepository,
            DonacionPdfService donacionPdfService,
            EmailServiceImpl emailService
    ) {
        this.donacionRepository = donacionRepository;
        this.usuarioRepository = usuarioRepository;
        this.donacionPdfService = donacionPdfService;
        this.emailService = emailService;
    }

    // =====================================================
    // DONAR
    // =====================================================

    @Override
    @Transactional
    public DonacionEntity donar(
            DonacionDTO dto,
            Authentication auth
    ) {
        if (auth == null || auth.getName() == null) {
            throw new RuntimeException("Usuario no autenticado");
        }

        UsuarioEntity usuario = usuarioRepository.findByEmail(auth.getName());

        if (usuario == null) {
            throw new RuntimeException("Usuario no encontrado");
        }

        if (dto == null) {
            throw new RuntimeException("Los datos de la donación son obligatorios");
        }

        if (dto.getCantidad() == null) {
            throw new RuntimeException("La cantidad es obligatoria");
        }

        if (dto.getCantidad().signum() <= 0) {
            throw new RuntimeException("La cantidad debe ser mayor que cero");
        }

        DonacionEntity donacion = new DonacionEntity();

        donacion.setCantidad(dto.getCantidad());
        donacion.setMensaje(dto.getMensaje());
        donacion.setMetodoPago(dto.getMetodoPago());
        donacion.setFecha(LocalDateTime.now());
        donacion.setUsuario(usuario);

        DonacionEntity guardada = donacionRepository.save(donacion);

        // PDF + EMAIL no deben romper la donación
        try {
            byte[] pdf = donacionPdfService.generarPdfDonacion(guardada);

            emailService.enviarPdfDonacion(
                    guardada.getUsuario().getEmail(),
                    pdf,
                    guardada.getMetodoPago(),
                    guardada.getCantidad().doubleValue()
            );

        } catch (Exception e) {
            System.err.println("ERROR EMAIL/PDF DONACION: " + e.getMessage());
        }

        return guardada;
    }

    // =====================================================
    // MIS DONACIONES - ENTIDAD
    // =====================================================

    @Override
    public List<DonacionEntity> misDonaciones(Authentication auth) {
        UsuarioEntity usuario = obtenerUsuarioAutenticado(auth);

        return donacionRepository.findByUsuarioOrderByFechaDesc(usuario);
    }

    // =====================================================
    // MIS DONACIONES - DTO LIMPIO PARA FRONTEND
    // =====================================================

    @Override
    public List<DonacionDTO> misDonacionesDto(Authentication auth) {
        UsuarioEntity usuario = obtenerUsuarioAutenticado(auth);

        return donacionRepository.listarMisDonacionesDto(
                usuario.getIdUsuario()
        );
    }

    // =====================================================
    // TODAS
    // =====================================================

    @Override
    public List<DonacionEntity> todas() {
        return donacionRepository.findAll();
    }

    // =====================================================
    // UTILIDAD PRIVADA
    // =====================================================

    private UsuarioEntity obtenerUsuarioAutenticado(Authentication auth) {
        if (auth == null || auth.getName() == null) {
            throw new RuntimeException("Usuario no autenticado");
        }

        UsuarioEntity usuario = usuarioRepository.findByEmail(auth.getName());

        if (usuario == null) {
            throw new RuntimeException("Usuario no encontrado");
        }

        return usuario;
    }
}