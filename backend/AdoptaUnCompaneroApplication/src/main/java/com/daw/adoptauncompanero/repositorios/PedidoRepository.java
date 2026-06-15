package com.daw.adoptauncompanero.repositorios;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.daw.adoptauncompanero.entities.PedidoEntity;

public interface PedidoRepository
        extends JpaRepository<PedidoEntity, Long> {

    List<PedidoEntity> findByUsuarioIdUsuario(
            Integer idUsuario
    );
}