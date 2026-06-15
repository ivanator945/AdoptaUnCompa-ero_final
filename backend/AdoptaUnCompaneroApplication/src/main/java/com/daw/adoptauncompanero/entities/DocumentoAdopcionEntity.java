package com.daw.adoptauncompanero.entities;

import java.time.LocalDateTime;

import com.daw.adoptauncompanero.entities.enums.EstadoDocumento;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "documentos_adopcion")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class DocumentoAdopcionEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_documento")
    private Long idDocumento;

    @OneToOne
    @JoinColumn(name = "id_solicitud")
    private SolicitudAdopcionEntity solicitud;

    @Column(name = "pdf_original")
    private String pdfOriginal;

    @Column(name = "pdf_firmado")
    private String pdfFirmado;

    @Column(name = "fecha_envio")
    private LocalDateTime fechaEnvio;

    @Column(name = "fecha_recepcion")
    private LocalDateTime fechaRecepcion;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_documento")
    private EstadoDocumento estadoDocumento;
}