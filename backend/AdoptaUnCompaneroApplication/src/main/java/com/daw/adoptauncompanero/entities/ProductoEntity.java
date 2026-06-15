package com.daw.adoptauncompanero.entities;

import java.math.BigDecimal;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "productos")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ProductoEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_producto")
    private Long idProducto;

    @Column(nullable = false)
    private String nombre;

    @Column(length = 3000)
    private String descripcion;

    @Column(nullable = false)
    private BigDecimal precio;

    private Integer stock;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String imagen;

    /*
     * Galería/carrusel de imágenes del producto.
     * Se guarda como JSON simple: ["url1", "url2", "..."].
     * Es compatible con productos antiguos que solo tengan imagen principal.
     */
    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String imagenes;

    @Lob
    @Column(columnDefinition = "LONGTEXT")
    private String especificaciones;

    private Boolean activo;
}
