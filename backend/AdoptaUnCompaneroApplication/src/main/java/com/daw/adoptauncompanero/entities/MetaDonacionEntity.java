package com.daw.adoptauncompanero.entities;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "metas_donacion")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MetaDonacionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_meta")
    private Integer id;

    private String titulo;

    private String descripcion;

    private Double objetivo;

    private Double recaudado;

    private Boolean activa;
}