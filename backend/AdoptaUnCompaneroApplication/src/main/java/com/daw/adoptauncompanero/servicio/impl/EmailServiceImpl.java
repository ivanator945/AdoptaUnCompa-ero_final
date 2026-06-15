package com.daw.adoptauncompanero.servicio.impl;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import com.daw.adoptauncompanero.servicio.interfaces.EmailService;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

@Service
public class EmailServiceImpl implements EmailService {

    private final JavaMailSender mailSender;

    @Value("${app.mail.from}")
    private String from;

    public EmailServiceImpl(
            JavaMailSender mailSender
    ) {
        this.mailSender = mailSender;
    }

    private String valor(
            String texto,
            String defecto
    ) {
        if (texto == null || texto.isBlank()) {
            return defecto;
        }

        return texto.trim();
    }

    @Override
    public void enviarEmailSimple(
            String para,
            String asunto,
            String cuerpo
    ) {
        if (para == null || para.isBlank()) {
            throw new IllegalArgumentException("El destinatario es obligatorio");
        }

        SimpleMailMessage mensaje = new SimpleMailMessage();

        mensaje.setFrom(from);
        mensaje.setTo(para);
        mensaje.setSubject(asunto);
        mensaje.setText(cuerpo);

        mailSender.send(mensaje);

        System.out.println("EMAIL SIMPLE ENVIADO A: " + para);
    }

    @Override
    public void enviarEmailHtml(
            String para,
            String asunto,
            String htmlCuerpo
    ) {
        if (para == null || para.isBlank()) {
            throw new IllegalArgumentException("El destinatario es obligatorio");
        }

        try {
            MimeMessage mensaje = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(
                    mensaje,
                    true,
                    "UTF-8"
            );

            helper.setFrom(from);
            helper.setTo(para);
            helper.setSubject(asunto);
            helper.setText(htmlCuerpo, true);

            mailSender.send(mensaje);

            System.out.println("EMAIL HTML ENVIADO A: " + para);

        } catch (MessagingException e) {
            throw new RuntimeException("Error preparando email HTML", e);
        } catch (Exception e) {
            throw new RuntimeException(
                    "Error enviando email HTML a " + para + ": " + e.getMessage(),
                    e
            );
        }
    }

    @Override
    public void notificarCambioEstadoSolicitud(
            String para,
            String nombreUsuario,
            String nombreAnimal,
            String estadoAnterior,
            String estadoNuevo,
            String comentario
    ) {
        String html = """
                <html>
                  <body style="font-family: Arial, sans-serif; background:#f6f8f7; padding:24px;">
                    <div style="max-width:700px; margin:auto; background:white; border-radius:18px; overflow:hidden; box-shadow:0 8px 24px rgba(0,0,0,0.08);">
                      <div style="background:#198754; color:white; padding:28px;">
                        <h1 style="margin:0;">AdoptaUnCompañero</h1>
                        <p style="margin:8px 0 0;">Actualización de solicitud</p>
                      </div>

                      <div style="padding:28px;">
                        <p>Hola <b>%s</b>,</p>

                        <p>
                          Tu solicitud de adopción para <b>%s</b> ha cambiado de estado.
                        </p>

                        <div style="background:#f1f5f9; padding:16px; border-radius:12px; margin:20px 0;">
                          <span style="color:#666;">%s</span>
                          &nbsp; → &nbsp;
                          <span style="color:#0d6efd; font-weight:bold;">%s</span>
                        </div>

                        <p><b>Comentario del centro:</b></p>
                        <p>%s</p>
                      </div>
                    </div>
                  </body>
                </html>
                """.formatted(
                valor(nombreUsuario, "usuario/a"),
                valor(nombreAnimal, "el animal seleccionado"),
                valor(estadoAnterior, "INICIO"),
                valor(estadoNuevo, "Actualizado"),
                valor(comentario, "Sin comentario")
        );

        enviarEmailHtml(
                para,
                "Actualización de tu solicitud de adopción",
                html
        );
    }

    @Override
    public void notificarCitaProgramada(
            String para,
            String nombreUsuario,
            String nombreAnimal,
            String fechaCita,
            String observaciones
    ) {
        String html = """
                <html>
                  <body style="font-family: Arial, sans-serif; background:#f6f8f7; padding:24px;">
                    <div style="max-width:700px; margin:auto; background:white; border-radius:18px; overflow:hidden; box-shadow:0 8px 24px rgba(0,0,0,0.08);">
                      <div style="background:#198754; color:white; padding:28px;">
                        <h1 style="margin:0;">Cita programada</h1>
                        <p style="margin:8px 0 0;">AdoptaUnCompañero</p>
                      </div>

                      <div style="padding:28px;">
                        <p>Hola <b>%s</b>,</p>

                        <p>
                          Se ha programado una cita para tu proceso de adopción de <b>%s</b>.
                        </p>

                        <div style="background:#eaf7ef; border-left:5px solid #198754; padding:16px; border-radius:12px; margin:22px 0;">
                          <p style="margin:6px 0;"><b>Fecha:</b> %s</p>
                          <p style="margin:6px 0;"><b>Observaciones:</b> %s</p>
                        </div>
                      </div>
                    </div>
                  </body>
                </html>
                """.formatted(
                valor(nombreUsuario, "usuario/a"),
                valor(nombreAnimal, "el animal seleccionado"),
                valor(fechaCita, "Sin fecha"),
                valor(observaciones, "Sin observaciones")
        );

        enviarEmailHtml(
                para,
                "Cita programada para tu adopción",
                html
        );
    }

    @Override
    public void enviarPdfDonacion(
            String destino,
            byte[] pdf,
            String metodo,
            Double cantidad
    ) {
        enviarPdfTexto(
                destino,
                "Donación pendiente de pago",
                """
                Tu donación está pendiente de pago.

                Cantidad: %s €
                Método: %s

                Revisa el PDF adjunto para completar el pago.
                """.formatted(
                        cantidad == null ? "0.00" : cantidad,
                        valor(metodo, "No especificado")
                ),
                pdf,
                "donacion.pdf"
        );
    }

    @Override
    public void enviarPdfSolicitud(
            String destino,
            byte[] pdf,
            String nombreAnimal
    ) {
        enviarPdfTexto(
                destino,
                "Solicitud de adopción",
                """
                Hola.

                Adjuntamos la solicitud de adopción para %s.

                Por favor:
                1. Descarga el PDF.
                2. Fírmalo.
                3. Súbelo desde tu área personal.

                Gracias.
                """.formatted(valor(nombreAnimal, "el animal seleccionado")),
                pdf,
                "solicitud_adopcion.pdf"
        );
    }

    @Override
    public void enviarPdfSolicitudParaFirma(
            String destino,
            String nombreUsuario,
            String nombreAnimal,
            byte[] pdf
    ) {
        String html = """
                <html>
                  <body style="font-family: Arial, sans-serif; background:#f6f8f7; padding:24px;">
                    <div style="max-width:720px; margin:auto; background:white; border-radius:18px; overflow:hidden; box-shadow:0 8px 24px rgba(0,0,0,0.08);">

                      <div style="background:#198754; color:white; padding:30px;">
                        <h1 style="margin:0;">Firma tu solicitud de adopción</h1>
                        <p style="margin:8px 0 0;">AdoptaUnCompañero</p>
                      </div>

                      <div style="padding:30px;">
                        <p>Hola <b>%s</b>,</p>

                        <p>
                          Te adjuntamos el PDF de tu solicitud de adopción para <b>%s</b>.
                        </p>

                        <p>Para continuar con el proceso:</p>

                        <ol>
                          <li>Descarga el PDF adjunto.</li>
                          <li>Revísalo.</li>
                          <li>Fírmalo.</li>
                          <li>Súbelo desde tu área personal en <b>Mis Solicitudes</b>.</li>
                        </ol>

                        <div style="background:#eaf7ef; border-left:5px solid #198754; padding:16px; border-radius:12px; margin:22px 0;">
                          <b>Importante:</b> El proceso no continuará hasta que subas el PDF firmado.
                        </div>

                        <p>
                          Gracias por confiar en AdoptaUnCompañero.
                        </p>

                        <hr style="border:none; border-top:1px solid #eee;">

                        <p style="font-size:13px; color:#666;">
                          Este correo ha sido enviado automáticamente.
                        </p>
                      </div>

                    </div>
                  </body>
                </html>
                """.formatted(
                valor(nombreUsuario, "usuario/a"),
                valor(nombreAnimal, "el animal seleccionado")
        );

        enviarPdfHtml(
                destino,
                "Firma tu solicitud de adopción",
                html,
                pdf,
                "solicitud_adopcion.pdf"
        );
    }

    @Override
    public void enviarJustificanteDonacion(
            String destino,
            String nombreUsuario,
            Double cantidad,
            String metodoPago,
            String mensajeSolidario,
            byte[] pdf
    ) {
        String html = """
                <html>
                  <body style="font-family: Arial, sans-serif; background:#f6f8f7; padding:24px;">
                    <div style="max-width:720px; margin:auto; background:white; border-radius:18px; overflow:hidden; box-shadow:0 8px 24px rgba(0,0,0,0.08);">

                      <div style="background:#198754; color:white; padding:30px;">
                        <h1 style="margin:0;">Gracias por tu donación</h1>
                        <p style="margin:8px 0 0;">AdoptaUnCompañero</p>
                      </div>

                      <div style="padding:30px;">
                        <p>Hola <b>%s</b>,</p>

                        <p>
                          Queremos darte las gracias por confiar en nosotros y apoyar a los animales
                          que esperan una segunda oportunidad.
                        </p>

                        <div style="background:#eaf7ef; border-left:5px solid #198754; padding:16px; border-radius:12px; margin:22px 0;">
                          <p style="margin:6px 0;"><b>Importe donado:</b> %.2f €</p>
                          <p style="margin:6px 0;"><b>Método de pago:</b> %s</p>
                        </div>

                        <p>
                          Hemos adjuntado el justificante de tu donación en PDF.
                        </p>

                        <p>
                          Tu ayuda contribuye al cuidado veterinario, alimentación,
                          mantenimiento del refugio y bienestar de nuestros animales.
                        </p>

                        <p><b>Mensaje solidario:</b></p>
                        <p>%s</p>

                        <hr style="border:none; border-top:1px solid #eee;">

                        <p style="font-size:13px; color:#666;">
                          Este correo ha sido enviado automáticamente.
                        </p>
                      </div>

                    </div>
                  </body>
                </html>
                """.formatted(
                valor(nombreUsuario, "usuario/a"),
                cantidad == null ? 0.0 : cantidad,
                valor(metodoPago, "Donación solidaria"),
                valor(mensajeSolidario, "Gracias por ayudar a nuestros animales.")
        );

        enviarPdfHtml(
                destino,
                "Justificante de tu donación - AdoptaUnCompañero",
                html,
                pdf,
                "justificante_donacion.pdf"
        );
    }


    @Override
    public void enviarPdfCitaVeterinaria(
            String destino,
            String nombreUsuario,
            String nombreMascota,
            String nombreEspecialista,
            String fechaCita,
            String motivoConsulta,
            byte[] pdf
    ) {
        String html = """
                <html>
                  <body style="font-family: Arial, sans-serif; background:#f6f8f7; padding:24px;">
                    <div style="max-width:720px; margin:auto; background:white; border-radius:18px; overflow:hidden; box-shadow:0 8px 24px rgba(0,0,0,0.08);">
                      <div style="background:#198754; color:white; padding:30px;">
                        <h1 style="margin:0;">Cita reservada</h1>
                        <p style="margin:8px 0 0;">AdoptaUnCompañero</p>
                      </div>
                      <div style="padding:30px;">
                        <p>Hola <b>%s</b>,</p>
                        <p>Tu cita ha quedado reservada correctamente. Adjuntamos un PDF como resguardo.</p>
                        <div style="background:#eaf7ef; border-left:5px solid #198754; padding:16px; border-radius:12px; margin:22px 0;">
                          <p style="margin:6px 0;"><b>Mascota:</b> %s</p>
                          <p style="margin:6px 0;"><b>Profesional:</b> %s</p>
                          <p style="margin:6px 0;"><b>Fecha y hora:</b> %s</p>
                          <p style="margin:6px 0;"><b>Motivo:</b> %s</p>
                        </div>
                        <p>Guarda este correo como comprobante de tu cita.</p>
                      </div>
                    </div>
                  </body>
                </html>
                """.formatted(
                valor(nombreUsuario, "usuario/a"),
                valor(nombreMascota, "Mascota"),
                valor(nombreEspecialista, "Especialista"),
                valor(fechaCita, "Sin fecha"),
                valor(motivoConsulta, "Sin motivo")
        );

        enviarPdfHtml(
                destino,
                "Resguardo de tu cita veterinaria - AdoptaUnCompañero",
                html,
                pdf,
                "resguardo_cita_veterinaria.pdf"
        );
    }


    @Override
    public void enviarPdfCancelacionCitaVeterinaria(
            String destino,
            String nombreDestinatario,
            String nombreMascota,
            String nombreEspecialista,
            String fechaCita,
            String motivoCancelacion,
            byte[] pdf
    ) {
        String html = """
                <html>
                  <body style="font-family: Arial, sans-serif; background:#f6f8f7; padding:24px;">
                    <div style="max-width:720px; margin:auto; background:white; border-radius:18px; overflow:hidden; box-shadow:0 8px 24px rgba(0,0,0,0.08);">
                      <div style="background:#b8322a; color:white; padding:30px;">
                        <h1 style="margin:0;">Cita cancelada</h1>
                        <p style="margin:8px 0 0;">AdoptaUnCompañero</p>
                      </div>
                      <div style="padding:30px;">
                        <p>Hola <b>%s</b>,</p>
                        <p>Te informamos de que la cita indicada ha sido cancelada. Adjuntamos un PDF con el justificante y el motivo.</p>
                        <div style="background:#fff1f0; border-left:5px solid #b8322a; padding:16px; border-radius:12px; margin:22px 0;">
                          <p style="margin:6px 0;"><b>Mascota:</b> %s</p>
                          <p style="margin:6px 0;"><b>Profesional:</b> %s</p>
                          <p style="margin:6px 0;"><b>Fecha y hora:</b> %s</p>
                          <p style="margin:6px 0;"><b>Motivo de cancelación:</b> %s</p>
                        </div>
                        <p>La franja queda liberada y podrá reservarse otra hora disponible desde el área correspondiente.</p>
                        <hr style="border:none; border-top:1px solid #eee;">
                        <p style="font-size:13px; color:#666;">Este correo ha sido enviado automáticamente.</p>
                      </div>
                    </div>
                  </body>
                </html>
                """.formatted(
                valor(nombreDestinatario, "usuario/a"),
                valor(nombreMascota, "Mascota"),
                valor(nombreEspecialista, "Especialista"),
                valor(fechaCita, "Sin fecha"),
                valor(motivoCancelacion, "Sin motivo indicado")
        );

        enviarPdfHtml(
                destino,
                "Justificante de cancelación de cita - AdoptaUnCompañero",
                html,
                pdf,
                "cancelacion_cita_veterinaria.pdf"
        );
    }

    private void enviarPdfTexto(
            String destino,
            String asunto,
            String cuerpo,
            byte[] pdf,
            String nombreArchivo
    ) {
        if (destino == null || destino.isBlank()) {
            throw new IllegalArgumentException("El destinatario del email es obligatorio");
        }

        if (pdf == null || pdf.length == 0) {
            throw new IllegalArgumentException("El PDF adjunto está vacío");
        }

        try {
            MimeMessage mensaje = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(
                    mensaje,
                    true,
                    "UTF-8"
            );

            helper.setFrom(from);
            helper.setTo(destino);
            helper.setSubject(asunto);
            helper.setText(cuerpo, false);

            ByteArrayResource archivoPdf = new ByteArrayResource(pdf) {
                @Override
                public String getFilename() {
                    return nombreArchivo;
                }
            };

            helper.addAttachment(
                    nombreArchivo,
                    archivoPdf,
                    "application/pdf"
            );

            mailSender.send(mensaje);

            System.out.println("EMAIL CON PDF ENVIADO A: " + destino);

        } catch (MessagingException e) {
            throw new RuntimeException("Error preparando email con PDF", e);
        } catch (Exception e) {
            throw new RuntimeException(
                    "Error enviando email con PDF a " + destino + ": " + e.getMessage(),
                    e
            );
        }
    }

    private void enviarPdfHtml(
            String destino,
            String asunto,
            String html,
            byte[] pdf,
            String nombreArchivo
    ) {
        if (destino == null || destino.isBlank()) {
            throw new IllegalArgumentException("El destinatario del email es obligatorio");
        }

        if (pdf == null || pdf.length == 0) {
            throw new IllegalArgumentException("El PDF adjunto está vacío");
        }

        try {
            System.out.println("=================================");
            System.out.println("PREPARANDO GMAIL CON PDF");
            System.out.println("FROM: " + from);
            System.out.println("TO: " + destino);
            System.out.println("ASUNTO: " + asunto);
            System.out.println("PDF BYTES: " + pdf.length);
            System.out.println("=================================");

            MimeMessage mensaje = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(
                    mensaje,
                    true,
                    "UTF-8"
            );

            helper.setFrom(from);
            helper.setTo(destino);
            helper.setSubject(asunto);
            helper.setText(html, true);

            ByteArrayResource archivoPdf = new ByteArrayResource(pdf) {
                @Override
                public String getFilename() {
                    return nombreArchivo;
                }
            };

            helper.addAttachment(
                    nombreArchivo,
                    archivoPdf,
                    "application/pdf"
            );

            mailSender.send(mensaje);

            System.out.println("=================================");
            System.out.println("GMAIL ENVIADO CORRECTAMENTE A: " + destino);
            System.out.println("=================================");

        } catch (MessagingException e) {
            throw new RuntimeException("Error preparando email HTML con PDF", e);
        } catch (Exception e) {
            throw new RuntimeException(
                    "Error enviando email con PDF a " + destino + ": " + e.getMessage(),
                    e
            );
        }
    }
}