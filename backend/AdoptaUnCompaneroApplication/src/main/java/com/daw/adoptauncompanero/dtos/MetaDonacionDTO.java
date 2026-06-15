package com.daw.adoptauncompanero.dtos;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MetaDonacionDTO {

    private Integer id;
    private String titulo;
    private String descripcion;
    private Double objetivo;
    private Double recaudado;
    private Boolean activa;
}