package com.daw.adoptauncompanero.servicio.util;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class DonacionPdfGenerator {

    private DonacionPdfGenerator() {
    }

    public static byte[] generar(
            Long idDonacion,
            String nombreUsuario,
            String emailUsuario,
            Double cantidad,
            String metodoPago,
            String mensajeSolidario
    ) {
        String fecha = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm"));

        String idTexto = idDonacion == null
                ? "N/D"
                : String.valueOf(idDonacion);

        String nombre = limpiar(nombreUsuario, "Usuario");
        String email = limpiar(emailUsuario, "Sin email");
        String metodo = limpiar(metodoPago, "Donacion solidaria");
        String mensaje = limpiar(mensajeSolidario, "Gracias por ayudar a nuestros animales.");
        double importe = cantidad == null ? 0.0 : cantidad;

        StringBuilder stream = new StringBuilder();

        // Fondo general
        rectFill(stream, 0, 0, 595, 842, 0.97, 0.98, 0.97);

        // Cabecera verde
        rectFill(stream, 0, 742, 595, 100, 0.10, 0.53, 0.33);
        text(stream, "AdoptaUnCompanero", 40, 800, 22, true, 1, 1, 1);
        text(stream, "Justificante oficial de donacion", 40, 772, 14, false, 1, 1, 1);

        // Tarjeta principal
        rectFill(stream, 35, 110, 525, 600, 1, 1, 1);
        rectStroke(stream, 35, 110, 525, 600, 0.86, 0.90, 0.87);

        // Titulo documento
        text(stream, "JUSTIFICANTE DE DONACION", 60, 675, 18, true, 0.10, 0.53, 0.33);
        line(stream, 60, 662, 535, 662, 0.86, 0.90, 0.87);

        // Datos justificante
        text(stream, "Numero de donacion", 60, 635, 10, true, 0.40, 0.45, 0.42);
        text(stream, "#" + idTexto, 60, 617, 12, false, 0.10, 0.12, 0.11);

        text(stream, "Fecha de emision", 300, 635, 10, true, 0.40, 0.45, 0.42);
        text(stream, fecha, 300, 617, 12, false, 0.10, 0.12, 0.11);

        // Bloque donante
        rectFill(stream, 55, 520, 485, 72, 0.94, 0.98, 0.95);
        rectStroke(stream, 55, 520, 485, 72, 0.78, 0.90, 0.82);

        text(stream, "Datos del donante", 70, 570, 13, true, 0.10, 0.53, 0.33);
        text(stream, "Nombre: " + nombre, 70, 548, 11, false, 0.10, 0.12, 0.11);
        text(stream, "Email: " + email, 70, 530, 11, false, 0.10, 0.12, 0.11);

        // Importe destacado
        rectFill(stream, 55, 430, 485, 70, 0.10, 0.53, 0.33);
        text(stream, "IMPORTE DONADO", 75, 475, 11, true, 1, 1, 1);
        text(stream, String.format(Locale.US, "%.2f EUR", importe), 75, 448, 23, true, 1, 1, 1);
        text(stream, "Metodo de pago: " + metodo, 300, 450, 11, false, 1, 1, 1);

        // Destino
        text(stream, "Destino de la donacion", 60, 395, 14, true, 0.10, 0.53, 0.33);

        List<String> destinoLineas = wrap(
                "Esta aportacion se destina al cuidado veterinario, alimentacion, medicacion, mantenimiento del refugio y bienestar de los animales que esperan una segunda oportunidad.",
                88
        );

        int yDestino = 372;

        for (String l : destinoLineas) {
            text(stream, l, 60, yDestino, 10.5, false, 0.15, 0.18, 0.16);
            yDestino -= 15;
        }

        // Mensaje solidario
        text(stream, "Mensaje solidario", 60, 305, 14, true, 0.10, 0.53, 0.33);

        rectFill(stream, 55, 205, 485, 82, 0.98, 0.99, 0.98);
        rectStroke(stream, 55, 205, 485, 82, 0.86, 0.90, 0.87);

        List<String> mensajeLineas = wrap(mensaje, 82);
        int yMensaje = 265;

        for (String l : mensajeLineas) {
            if (yMensaje < 220) {
                break;
            }

            text(stream, l, 70, yMensaje, 10.5, false, 0.15, 0.18, 0.16);
            yMensaje -= 15;
        }

        // Agradecimiento
        text(stream, "Gracias por confiar en AdoptaUnCompanero.", 60, 170, 13, true, 0.10, 0.53, 0.33);
        text(stream, "Tu ayuda nos permite seguir rescatando, cuidando y buscando familias responsables para nuestros animales.", 60, 148, 10, false, 0.30, 0.34, 0.32);

        // Pie
        line(stream, 60, 130, 535, 130, 0.86, 0.90, 0.87);
        text(stream, "Documento generado automaticamente. Este justificante acredita el registro de la donacion en el sistema.", 60, 112, 8.5, false, 0.45, 0.48, 0.46);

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

        int xref1 = pdf.length();
        pdf.append(obj1);

        int xref2 = pdf.length();
        pdf.append(obj2);

        int xref3 = pdf.length();
        pdf.append(obj3);

        int xref4 = pdf.length();
        pdf.append(obj4);

        int xref5 = pdf.length();
        pdf.append(obj5);

        int xref6 = pdf.length();
        pdf.append(obj6Header);
        pdf.append(contenidoStream);
        pdf.append(obj6Footer);

        int xrefStart = pdf.length();

        pdf.append("xref\n");
        pdf.append("0 7\n");
        pdf.append("0000000000 65535 f \n");
        pdf.append(String.format("%010d 00000 n \n", xref1));
        pdf.append(String.format("%010d 00000 n \n", xref2));
        pdf.append(String.format("%010d 00000 n \n", xref3));
        pdf.append(String.format("%010d 00000 n \n", xref4));
        pdf.append(String.format("%010d 00000 n \n", xref5));
        pdf.append(String.format("%010d 00000 n \n", xref6));
        pdf.append("trailer\n");
        pdf.append("<< /Size 7 /Root 1 0 R >>\n");
        pdf.append("startxref\n");
        pdf.append(xrefStart).append("\n");
        pdf.append("%%EOF");

        return pdf.toString().getBytes(StandardCharsets.ISO_8859_1);
    }

    private static void text(
            StringBuilder sb,
            String texto,
            double x,
            double y,
            double size,
            boolean bold,
            double r,
            double g,
            double b
    ) {
        sb.append("BT\n");
        sb.append(String.format(Locale.US, "%.3f %.3f %.3f rg\n", r, g, b));
        sb.append(bold ? "/F2 " : "/F1 ");
        sb.append(String.format(Locale.US, "%.2f Tf\n", size));
        sb.append(String.format(Locale.US, "%.2f %.2f Td\n", x, y));
        sb.append("(").append(escapePdf(normalizar(texto))).append(") Tj\n");
        sb.append("ET\n");
    }

    private static void rectFill(
            StringBuilder sb,
            double x,
            double y,
            double w,
            double h,
            double r,
            double g,
            double b
    ) {
        sb.append("q\n");
        sb.append(String.format(Locale.US, "%.3f %.3f %.3f rg\n", r, g, b));
        sb.append(String.format(Locale.US, "%.2f %.2f %.2f %.2f re\n", x, y, w, h));
        sb.append("f\n");
        sb.append("Q\n");
    }

    private static void rectStroke(
            StringBuilder sb,
            double x,
            double y,
            double w,
            double h,
            double r,
            double g,
            double b
    ) {
        sb.append("q\n");
        sb.append(String.format(Locale.US, "%.3f %.3f %.3f RG\n", r, g, b));
        sb.append("1 w\n");
        sb.append(String.format(Locale.US, "%.2f %.2f %.2f %.2f re\n", x, y, w, h));
        sb.append("S\n");
        sb.append("Q\n");
    }

    private static void line(
            StringBuilder sb,
            double x1,
            double y1,
            double x2,
            double y2,
            double r,
            double g,
            double b
    ) {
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

            if (actual.length() > 0) {
                actual.append(" ");
            }

            actual.append(palabra);
        }

        if (actual.length() > 0) {
            lineas.add(actual.toString());
        }

        return lineas;
    }

    private static String limpiar(String texto, String defecto) {
        if (texto == null || texto.isBlank()) {
            return defecto;
        }

        return texto
                .replace("(", "")
                .replace(")", "")
                .replace("\\", "")
                .trim();
    }

    private static String escapePdf(String texto) {
        return texto
                .replace("\\", "\\\\")
                .replace("(", "\\(")
                .replace(")", "\\)");
    }

    private static String normalizar(String texto) {
        if (texto == null) {
            return "";
        }

        return texto
                .replace("á", "a")
                .replace("é", "e")
                .replace("í", "i")
                .replace("ó", "o")
                .replace("ú", "u")
                .replace("Á", "A")
                .replace("É", "E")
                .replace("Í", "I")
                .replace("Ó", "O")
                .replace("Ú", "U")
                .replace("ñ", "n")
                .replace("Ñ", "N")
                .replace("ü", "u")
                .replace("Ü", "U")
                .replace("€", "EUR")
                .replace("º", "")
                .replace("ª", "");
    }
}