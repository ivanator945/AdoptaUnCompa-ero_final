package com.daw.adoptauncompanero.repositorios;

import com.daw.adoptauncompanero.entities.ProductoEntity;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductoRepository extends JpaRepository<ProductoEntity, Long> {
}