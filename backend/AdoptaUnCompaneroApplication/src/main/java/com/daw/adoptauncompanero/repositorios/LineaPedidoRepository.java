package com.daw.adoptauncompanero.repositorios;

import org.springframework.data.jpa.repository.JpaRepository;

import com.daw.adoptauncompanero.entities.LineaPedidoEntity;

public interface LineaPedidoRepository
        extends JpaRepository<LineaPedidoEntity, Long> {

}