package com.daw.adoptauncompanero.servicio.util;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class CitaPdfGenerator {

    private CitaPdfGenerator() {
    }

    public static byte[] generarReserva(
            Integer idCita,
            String nombreCliente,
            String emailCliente,
            String nombreMascota,
            String especieMascota,
            String nombreEspecialista,
            String fechaCita,
            String lugar,
            String motivoConsulta,
            String sintomas
    ) {
        return generarDocumento(
                "RESGUARDO DE CITA",
                "Cita reservada correctamente",
                "Este documento confirma que la cita ha quedado registrada en el sistema.",
                idCita,
                nombreCliente,
                emailCliente,
                nombreMascota,
                especieMascota,
                nombreEspecialista,
                fechaCita,
                lugar,
                "Motivo de la cita",
                motivoConsulta,
                "Sintomas / explicacion",
                sintomas,
                false
        );
    }

    public static byte[] generarCancelacion(
            Integer idCita,
            String nombreCliente,
            String emailCliente,
            String nombreMascota,
            String especieMascota,
            String nombreEspecialista,
            String fechaCita,
            String lugar,
            String canceladaPor,
            String motivoCancelacion
    ) {
        return generarDocumento(
                "JUSTIFICANTE DE CANCELACION",
                "Cita cancelada",
                "Este documento acredita la cancelacion de la cita. La franja horaria queda liberada para nuevas reservas.",
                idCita,
                nombreCliente,
                emailCliente,
                nombreMascota,
                especieMascota,
                nombreEspecialista,
                fechaCita,
                lugar,
                "Cancelada por",
                canceladaPor,
                "Motivo de cancelacion",
                motivoCancelacion,
                true
        );
    }

    private static byte[] generarDocumento(
            String tituloDocumento,
            String subtitulo,
            String descripcion,
            Integer idCita,
            String nombreCliente,
            String emailCliente,
            String nombreMascota,
            String especieMascota,
            String nombreEspecialista,
            String fechaCita,
            String lugar,
            String etiquetaBloqueUno,
            String textoBloqueUno,
            String etiquetaBloqueDos,
            String textoBloqueDos,
            boolean cancelacion
    ) {
        String fechaEmision = LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));
        String idTexto = idCita == null ? "N/D" : String.valueOf(idCita);
        String cliente = limpiar(nombreCliente, "Usuario/a");
        String email = limpiar(emailCliente, "Sin email");
        String mascota = limpiar(nombreMascota, "Mascota");
        String especie = limpiar(especieMascota, "No indicada");
        String profesional = limpiar(nombreEspecialista, "Especialista");
        String fecha = limpiar(fechaCita, "Sin fecha");
        String ubicacion = limpiar(lugar, "Centro veterinario colaborador");
        String detalleUno = limpiar(textoBloqueUno, "Sin informacion");
        String detalleDos = limpiar(textoBloqueDos, "Sin informacion adicional");

        double rPrincipal = cancelacion ? 0.80 : 0.10;
        double gPrincipal = cancelacion ? 0.22 : 0.53;
        double bPrincipal = cancelacion ? 0.18 : 0.33;

        StringBuilder stream = new StringBuilder();

        rectFill(stream, 0, 0, 595, 842, 0.97, 0.98, 0.97);
        rectFill(stream, 0, 742, 595, 100, rPrincipal, gPrincipal, bPrincipal);
        text(stream, "AdoptaUnCompanero", 40, 800, 22, true, 1, 1, 1);
        text(stream, subtitulo, 40, 772, 14, false, 1, 1, 1);

        rectFill(stream, 35, 92, 525, 620, 1, 1, 1);
        rectStroke(stream, 35, 92, 525, 620, 0.86, 0.90, 0.87);

        text(stream, tituloDocumento, 60, 676, 18, true, rPrincipal, gPrincipal, bPrincipal);
        line(stream, 60, 662, 535, 662, 0.86, 0.90, 0.87);

        text(stream, "Numero de cita", 60, 636, 10, true, 0.40, 0.45, 0.42);
        text(stream, "#" + idTexto, 60, 618, 12, false, 0.10, 0.12, 0.11);
        text(stream, "Fecha de emision", 300, 636, 10, true, 0.40, 0.45, 0.42);
        text(stream, fechaEmision, 300, 618, 12, false, 0.10, 0.12, 0.11);

        rectFill(stream, 55, 532, 485, 60, 0.94, 0.98, 0.95);
        rectStroke(stream, 55, 532, 485, 60, 0.78, 0.90, 0.82);
        text(stream, "Datos del cliente", 70, 574, 13, true, rPrincipal, gPrincipal, bPrincipal);
        text(stream, "Nombre: " + cliente, 70, 554, 10.5, false, 0.10, 0.12, 0.11);
        text(stream, "Email: " + email, 70, 538, 10.5, false, 0.10, 0.12, 0.11);

        rectFill(stream, 55, 448, 485, 62, rPrincipal, gPrincipal, bPrincipal);
        text(stream, "DETALLES DE LA CITA", 75, 488, 11, true, 1, 1, 1);
        text(stream, "Fecha y hora: " + fecha, 75, 468, 12, true, 1, 1, 1);
        text(stream, "Lugar: " + ubicacion, 300, 468, 10.5, false, 1, 1, 1);

        text(stream, "Profesional", 60, 412, 10, true, 0.40, 0.45, 0.42);
        text(stream, profesional, 60, 394, 12, false, 0.10, 0.12, 0.11);
        text(stream, "Mascota", 300, 412, 10, true, 0.40, 0.45, 0.42);
        text(stream, mascota + " - " + especie, 300, 394, 12, false, 0.10, 0.12, 0.11);

        text(stream, etiquetaBloqueUno, 60, 350, 14, true, rPrincipal, gPrincipal, bPrincipal);
        rectFill(stream, 55, 286, 485, 48, 0.98, 0.99, 0.98);
        rectStroke(stream, 55, 286, 485, 48, 0.86, 0.90, 0.87);
        int yUno = 318;
        for (String l : wrap(detalleUno, 88)) {
            if (yUno < 296) break;
            text(stream, l, 70, yUno, 10.5, false, 0.15, 0.18, 0.16);
            yUno -= 15;
        }

        text(stream, etiquetaBloqueDos, 60, 252, 14, true, rPrincipal, gPrincipal, bPrincipal);
        rectFill(stream, 55, 158, 485, 76, 0.98, 0.99, 0.98);
        rectStroke(stream, 55, 158, 485, 76, 0.86, 0.90, 0.87);
        int yDos = 212;
        for (String l : wrap(detalleDos, 88)) {
            if (yDos < 172) break;
            text(stream, l, 70, yDos, 10.5, false, 0.15, 0.18, 0.16);
            yDos -= 15;
        }

        List<String> desc = wrap(descripcion, 88);
        int yDesc = 130;
        for (String l : desc) {
            text(stream, l, 60, yDesc, 9.5, false, 0.30, 0.34, 0.32);
            yDesc -= 14;
        }
        line(stream, 60, 105, 535, 105, 0.86, 0.90, 0.87);
        text(stream, "Documento generado automaticamente por AdoptaUnCompanero.", 60, 88, 8.5, false, 0.45, 0.48, 0.46);

        return crearPdf(stream.toString());
    }

    private static byte[] crearPdf(String contenidoStream) {
        byte[] streamBytes = contenidoStream.getBytes(StandardCharsets.ISO_8859_1);
        String obj1 = "1 0 obj\n<< /Type /Catalog /Pages 2 0 R >>\nendobj\n";
        String obj2 = "2 0 obj\n<< /Type /Pages /Kids [3 0 R] /Count 1 >>\nendobj\n";
        String obj3 = """
                3 0 obj
                << /Type /Page
                   /Parent 2 0 R
                   /MediaBox [0 0 595 842]
                   /Resources <<
                     /Font <<
                       /F1 4 0 R
                       /F2 5 0 R
                     >>
                   >>
                   /Contents 6 0 R
                >>
                endobj
                """;
        String obj4 = "4 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica >>\nendobj\n";
        String obj5 = "5 0 obj\n<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold >>\nendobj\n";
        String obj6Header = "6 0 obj\n<< /Length " + streamBytes.length + " >>\nstream\n";
        String obj6Footer = "\nendstream\nendobj\n";
        StringBuilder pdf = new StringBuilder();
        pdf.append("%PDF-1.4\n");
        int xref1 = pdf.length(); pdf.append(obj1);
        int xref2 = pdf.length(); pdf.append(obj2);
        int xref3 = pdf.length(); pdf.append(obj3);
        int xref4 = pdf.length(); pdf.append(obj4);
        int xref5 = pdf.length(); pdf.append(obj5);
        int xref6 = pdf.length(); pdf.append(obj6Header).append(contenidoStream).append(obj6Footer);
        int xrefStart = pdf.length();
        pdf.append("xref\n0 7\n0000000000 65535 f \n");
        pdf.append(String.format("%010d 00000 n \n", xref1));
        pdf.append(String.format("%010d 00000 n \n", xref2));
        pdf.append(String.format("%010d 00000 n \n", xref3));
        pdf.append(String.format("%010d 00000 n \n", xref4));
        pdf.append(String.format("%010d 00000 n \n", xref5));
        pdf.append(String.format("%010d 00000 n \n", xref6));
        pdf.append("trailer\n<< /Size 7 /Root 1 0 R >>\nstartxref\n").append(xrefStart).append("\n%%EOF");
        return pdf.toString().getBytes(StandardCharsets.ISO_8859_1);
    }

    private static void text(StringBuilder sb, String texto, double x, double y, double size, boolean bold, double r, double g, double b) {
        sb.append("BT\n");
        sb.append(String.format(Locale.US, "%.3f %.3f %.3f rg\n", r, g, b));
        sb.append(bold ? "/F2 " : "/F1 ");
        sb.append(String.format(Locale.US, "%.2f Tf\n", size));
        sb.append(String.format(Locale.US, "%.2f %.2f Td\n", x, y));
        sb.append("(").append(escapePdf(normalizar(texto))).append(") Tj\n");
        sb.append("ET\n");
    }

    private static void rectFill(StringBuilder sb, double x, double y, double w, double h, double r, double g, double b) {
        sb.append("q\n");
        sb.append(String.format(Locale.US, "%.3f %.3f %.3f rg\n", r, g, b));
        sb.append(String.format(Locale.US, "%.2f %.2f %.2f %.2f re\n", x, y, w, h));
        sb.append("f\nQ\n");
    }

    private static void rectStroke(StringBuilder sb, double x, double y, double w, double h, double r, double g, double b) {
        sb.append("q\n");
        sb.append(String.format(Locale.US, "%.3f %.3f %.3f RG\n", r, g, b));
        sb.append("1 w\n");
        sb.append(String.format(Locale.US, "%.2f %.2f %.2f %.2f re\n", x, y, w, h));
        sb.append("S\nQ\n");
    }

    private static void line(StringBuilder sb, double x1, double y1, double x2, double y2, double r, double g, double b) {
        sb.append("q\n");
        sb.append(String.format(Locale.US, "%.3f %.3f %.3f RG\n", r, g, b));
        sb.append("1 w\n");
        sb.append(String.format(Locale.US, "%.2f %.2f m %.2f %.2f l S\n", x1, y1, x2, y2));
        sb.append("Q\n");
    }

    private static List<String> wrap(String texto, int max) {
        List<String> lineas = new ArrayList<>();
        String limpio = normalizar(limpiar(texto, ""));
        String[] palabras = limpio.split("\\s+");
        StringBuilder actual = new StringBuilder();
        for (String palabra : palabras) {
            if (actual.length() + palabra.length() + 1 > max) {
                lineas.add(actual.toString());
                actual = new StringBuilder();
            }
            if (actual.length() > 0) actual.append(" ");
            actual.append(palabra);
        }
        if (actual.length() > 0) lineas.add(actual.toString());
        return lineas;
    }

    private static String limpiar(String texto, String defecto) {
        if (texto == null || texto.isBlank()) return defecto;
        return texto.replace("(", "").replace(")", "").replace("\\", "").trim();
    }

    private static String escapePdf(String texto) {
        return texto.replace("\\", "\\\\").replace("(", "\\(").replace(")", "\\)");
    }

    private static String normalizar(String texto) {
        if (texto == null) return "";
        return texto
                .replace("á", "a").replace("é", "e").replace("í", "i").replace("ó", "o").replace("ú", "u")
                .replace("Á", "A").replace("É", "E").replace("Í", "I").replace("Ó", "O").replace("Ú", "U")
                .replace("ñ", "n").replace("Ñ", "N").replace("ü", "u").replace("Ü", "U")
                .replace("€", "EUR").replace("º", "").replace("ª", "");
    }
}
