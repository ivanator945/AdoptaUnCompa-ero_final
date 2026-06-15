package com.daw.adoptauncompanero.repositorios;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.daw.adoptauncompanero.entities.MetaDonacionEntity;

public interface MetaDonacionRepository extends JpaRepository<MetaDonacionEntity, Integer> {

    Optional<MetaDonacionEntity> findByActivaTrue();
}