package com.daw.adoptauncompanero.servicio.impl;

import java.io.ByteArrayOutputStream;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.daw.adoptauncompanero.entities.AnimalEntity;
import com.daw.adoptauncompanero.entities.EstadoSolicitudEntity;
import com.daw.adoptauncompanero.entities.SolicitudAdopcionEntity;
import com.daw.adoptauncompanero.entities.UsuarioEntity;
import com.daw.adoptauncompanero.repositorios.SolicitudAdopcionRepository;
import com.daw.adoptauncompanero.servicio.interfaces.PdfService;
import com.itextpdf.text.BaseColor;
import com.itextpdf.text.Chunk;
import com.itextpdf.text.Document;
import com.itextpdf.text.Element;
import com.itextpdf.text.Font;
import com.itextpdf.text.FontFactory;
import com.itextpdf.text.Paragraph;
import com.itextpdf.text.Phrase;
import com.itextpdf.text.Rectangle;
import com.itextpdf.text.pdf.PdfPCell;
import com.itextpdf.text.pdf.PdfPTable;
import com.itextpdf.text.pdf.PdfWriter;

@Service
public class PdfServiceImpl implements PdfService {

    private final SolicitudAdopcionRepository solicitudRepository;

    public PdfServiceImpl(
            SolicitudAdopcionRepository solicitudRepository
    ) {
        this.solicitudRepository = solicitudRepository;
    }

    // =====================================================
    // PDF POR ID DE SOLICITUD
    // =====================================================

    @Override
    @Transactional(readOnly = true)
    public byte[] generarPdfSolicitud(
            Integer idSolicitud
    ) {
        try {
            SolicitudAdopcionEntity solicitud = solicitudRepository
                    .buscarCompletaPorId(idSolicitud)
                    .orElseThrow(() -> new RuntimeException(
                            "No existe la solicitud con ID: " + idSolicitud
                    ));

            return crearPdfSolicitud(solicitud);

        } catch (Exception e) {
            e.printStackTrace();

            throw new RuntimeException(
                    "Error generando el PDF de solicitud: " + e.getMessage(),
                    e
            );
        }
    }

    // =====================================================
    // PDF POR USUARIO + ANIMAL
    // Este método lo exige tu interfaz PdfService.
    // =====================================================

    @Override
    public byte[] generarPdfSolicitud(
            UsuarioEntity usuario,
            AnimalEntity animal
    ) {
        try {
            SolicitudAdopcionEntity solicitud = new SolicitudAdopcionEntity();

            solicitud.setIdSolicitud(0);
            solicitud.setUsuario(usuario);
            solicitud.setAnimal(animal);
            solicitud.setComentarios("Solicitud generada desde usuario y animal.");

            return crearPdfSolicitud(solicitud);

        } catch (Exception e) {
            e.printStackTrace();

            throw new RuntimeException(
                    "Error generando el PDF de solicitud: " + e.getMessage(),
                    e
            );
        }
    }

    // =====================================================
    // CREACIÓN REAL DEL PDF
    // =====================================================

    private byte[] crearPdfSolicitud(
            SolicitudAdopcionEntity solicitud
    ) throws Exception {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();

        Document document = new Document();
        PdfWriter.getInstance(document, baos);

        document.open();

        Font tituloFont = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD,
                20,
                BaseColor.WHITE
        );

        Font subtituloFont = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD,
                14,
                new BaseColor(25, 135, 84)
        );

        Font normalFont = FontFactory.getFont(
                FontFactory.HELVETICA,
                11,
                BaseColor.DARK_GRAY
        );

        Font boldFont = FontFactory.getFont(
                FontFactory.HELVETICA_BOLD,
                11,
                BaseColor.BLACK
        );

        // =====================================================
        // CABECERA
        // =====================================================

        PdfPTable header = new PdfPTable(1);
        header.setWidthPercentage(100);

        PdfPCell headerCell = new PdfPCell(
                new Phrase("ADOPTA UN COMPAÑERO", tituloFont)
        );

        headerCell.setBackgroundColor(new BaseColor(25, 135, 84));
        headerCell.setHorizontalAlignment(Element.ALIGN_CENTER);
        headerCell.setVerticalAlignment(Element.ALIGN_MIDDLE);
        headerCell.setPadding(16);
        headerCell.setBorder(Rectangle.NO_BORDER);

        header.addCell(headerCell);
        document.add(header);

        Paragraph intro = new Paragraph(
                "Documento oficial de solicitud de adopción",
                subtituloFont
        );

        intro.setAlignment(Element.ALIGN_CENTER);
        intro.setSpacingBefore(18);
        intro.setSpacingAfter(18);

        document.add(intro);

        UsuarioEntity usuario = solicitud.getUsuario();
        AnimalEntity animal = solicitud.getAnimal();
        EstadoSolicitudEntity estado = solicitud.getEstado();

        PdfPTable tabla = new PdfPTable(2);
        tabla.setWidthPercentage(100);
        tabla.setWidths(new float[] { 35, 65 });
        tabla.setSpacingBefore(10);
        tabla.setSpacingAfter(20);

        addRow(
                tabla,
                "ID Solicitud",
                solicitud.getIdSolicitud() == null ? "No disponible" : String.valueOf(solicitud.getIdSolicitud()),
                boldFont,
                normalFont
        );

        addRow(
                tabla,
                "Fecha solicitud",
                fechaSolicitud(solicitud),
                boldFont,
                normalFont
        );

        addRow(
                tabla,
                "Estado solicitud",
                estado != null ? safe(estado.getNombre()) : "Sin estado",
                boldFont,
                normalFont
        );

        addSection(tabla, "DATOS DEL SOLICITANTE", boldFont);

        addRow(
                tabla,
                "Nombre",
                usuario != null ? safe(usuario.getNombre()) : "No disponible",
                boldFont,
                normalFont
        );

        addRow(
                tabla,
                "Email",
                usuario != null ? safe(usuario.getEmail()) : "No disponible",
                boldFont,
                normalFont
        );

        addSection(tabla, "DATOS DEL ANIMAL", boldFont);

        addRow(
                tabla,
                "Nombre animal",
                animal != null ? safe(animal.getNombre()) : "No disponible",
                boldFont,
                normalFont
        );

        addRow(
                tabla,
                "Especie",
                animal != null ? safe(animal.getEspecie()) : "No disponible",
                boldFont,
                normalFont
        );

        addRow(
                tabla,
                "Edad",
                animal != null && animal.getEdad() != null
                        ? animal.getEdad() + " años"
                        : "No disponible",
                boldFont,
                normalFont
        );

        addRow(
                tabla,
                "Tamaño",
                animal != null ? safe(animal.getTamano()) : "No disponible",
                boldFont,
                normalFont
        );

        addRow(
                tabla,
                "Estado animal",
                animal != null && animal.getEstado() != null
                        ? animal.getEstado().name()
                        : "No disponible",
                boldFont,
                normalFont
        );

        addSection(tabla, "INFORMACIÓN DEL ANIMAL", boldFont);

        addRow(
                tabla,
                "Personalidad",
                animal != null ? safe(animal.getPersonalidad()) : "No disponible",
                boldFont,
                normalFont
        );

        addRow(
                tabla,
                "Necesidades especiales",
                animal != null ? safe(animal.getNecesidadesEspeciales()) : "No disponible",
                boldFont,
                normalFont
        );

        addRow(
                tabla,
                "Estado sanitario",
                animal != null ? safe(animal.getEstadoSanitario()) : "No disponible",
                boldFont,
                normalFont
        );

        addSection(tabla, "COMENTARIOS DE LA SOLICITUD", boldFont);

        addRow(
                tabla,
                "Comentarios",
                safe(solicitud.getComentarios()),
                boldFont,
                normalFont
        );

        document.add(tabla);

        Paragraph legal = new Paragraph(
                """
                Mediante la firma de este documento, la persona solicitante declara que los datos indicados son correctos y acepta continuar con el proceso de adopción siguiendo las indicaciones del centro.
                """,
                normalFont
        );

        legal.setAlignment(Element.ALIGN_JUSTIFIED);
        legal.setSpacingAfter(25);

        document.add(legal);

        PdfPTable firmas = new PdfPTable(2);
        firmas.setWidthPercentage(100);
        firmas.setWidths(new float[] { 50, 50 });
        firmas.setSpacingBefore(20);

        PdfPCell firmaUsuario = new PdfPCell();
        firmaUsuario.setBorder(Rectangle.NO_BORDER);
        firmaUsuario.setPadding(10);
        firmaUsuario.addElement(new Paragraph("Firma del solicitante:", boldFont));
        firmaUsuario.addElement(new Paragraph("\n\n\n____________________________", normalFont));

        PdfPCell firmaCentro = new PdfPCell();
        firmaCentro.setBorder(Rectangle.NO_BORDER);
        firmaCentro.setPadding(10);
        firmaCentro.addElement(new Paragraph("Firma del centro:", boldFont));
        firmaCentro.addElement(new Paragraph("\n\n\n____________________________", normalFont));

        firmas.addCell(firmaUsuario);
        firmas.addCell(firmaCentro);

        document.add(firmas);

        document.add(Chunk.NEWLINE);

        Paragraph footer = new Paragraph(
                "Documento generado automáticamente por AdoptaUnCompañero.",
                FontFactory.getFont(
                        FontFactory.HELVETICA_OBLIQUE,
                        9,
                        BaseColor.GRAY
                )
        );

        footer.setAlignment(Element.ALIGN_CENTER);

        document.add(footer);

        document.close();

        return baos.toByteArray();
    }

    // =====================================================
    // HELPERS PDF
    // =====================================================

    private void addRow(
            PdfPTable table,
            String label,
            String value,
            Font labelFont,
            Font valueFont
    ) {
        PdfPCell c1 = new PdfPCell(
                new Phrase(label, labelFont)
        );

        c1.setBackgroundColor(new BaseColor(245, 247, 250));
        c1.setPadding(8);

        PdfPCell c2 = new PdfPCell(
                new Phrase(value == null ? "" : value, valueFont)
        );

        c2.setPadding(8);

        table.addCell(c1);
        table.addCell(c2);
    }

    private void addSection(
            PdfPTable table,
            String title,
            Font font
    ) {
        PdfPCell cell = new PdfPCell(
                new Phrase(title, font)
        );

        cell.setColspan(2);
        cell.setBackgroundColor(new BaseColor(220, 252, 231));
        cell.setPadding(9);
        cell.setHorizontalAlignment(Element.ALIGN_CENTER);

        table.addCell(cell);
    }

    private String fechaSolicitud(
            SolicitudAdopcionEntity solicitud
    ) {
        if (solicitud.getFechaSolicitud() == null) {
            return "Sin fecha";
        }

        return solicitud.getFechaSolicitud().format(
                DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm")
        );
    }

    private String safe(
            String value
    ) {
        return value == null || value.isBlank()
                ? "No disponible"
                : value;
    }
}