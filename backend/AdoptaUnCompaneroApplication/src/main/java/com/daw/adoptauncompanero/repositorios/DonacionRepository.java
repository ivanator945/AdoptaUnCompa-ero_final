package com.daw.adoptauncompanero.repositorios;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import com.daw.adoptauncompanero.dtos.DonacionDTO;
import com.daw.adoptauncompanero.entities.DonacionEntity;
import com.daw.adoptauncompanero.entities.UsuarioEntity;

@Repository
public interface DonacionRepository extends JpaRepository<DonacionEntity, Long> {

    List<DonacionEntity> findByUsuarioOrderByFechaDesc(UsuarioEntity usuario);

    @Query("""
        SELECT new com.daw.adoptauncompanero.dtos.DonacionDTO(
            d.idDonacion,
            d.cantidad,
            d.metodoPago,
            d.mensaje,
            d.fecha,
            u.nombre,
            u.email
        )
        FROM DonacionEntity d
        JOIN d.usuario u
        WHERE u.idUsuario = :idUsuario
        ORDER BY d.fecha DESC, d.idDonacion DESC
    """)
    List<DonacionDTO> listarMisDonacionesDto(Integer idUsuario);

    @Query("""
        SELECT new com.daw.adoptauncompanero.dtos.DonacionDTO(
            d.idDonacion,
            d.cantidad,
            d.metodoPago,
            d.mensaje,
            d.fecha,
            u.nombre,
            u.email
        )
        FROM DonacionEntity d
        LEFT JOIN d.usuario u
        ORDER BY d.fecha DESC, d.idDonacion DESC
    """)
    List<DonacionDTO> listarTodasDto();

    @Query("""
        SELECT COALESCE(SUM(d.cantidad), 0)
        FROM DonacionEntity d
    """)
    BigDecimal totalDonaciones();
}