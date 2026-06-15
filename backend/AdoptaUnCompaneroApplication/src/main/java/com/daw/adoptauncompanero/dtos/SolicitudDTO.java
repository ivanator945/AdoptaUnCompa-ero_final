package com.daw.adoptauncompanero.dtos;

import java.time.LocalDateTime;

public class SolicitudDTO {

	private Integer idSolicitud;
	private LocalDateTime fechaSolicitud;
	private String comentarios;
	private Integer idUsuario;
	private String nombreUsuario;
	private String emailUsuario;
	private Integer idAnimal;
	private String nombreAnimal;
	private Integer idEstado;
	private String nombreEstado;
	private Boolean pdfEnviado;
	private java.time.LocalDateTime fechaEnvioPdf;
	private String rutaPdfFirmado;
	private java.time.LocalDateTime fechaSubidaPdfFirmado;
	private Boolean cuestionarioHabilitado;
	private Boolean cuestionarioCompletado;
	private java.time.LocalDateTime fechaEnvioCuestionario;
	private java.time.LocalDateTime fechaRespuestaCuestionario;
	private String respuestasCuestionario;
	private java.time.LocalDateTime fechaUltimoCambio;

	public SolicitudDTO() {
	}

	public SolicitudDTO(Integer idSolicitud, LocalDateTime fechaSolicitud, String comentarios, Integer idUsuario,
			String nombreUsuario, String emailUsuario, Integer idAnimal, String nombreAnimal, Integer idEstado,
			String nombreEstado) {
		this.idSolicitud = idSolicitud;
		this.fechaSolicitud = fechaSolicitud;
		this.comentarios = comentarios;
		this.idUsuario = idUsuario;
		this.nombreUsuario = nombreUsuario;
		this.emailUsuario = emailUsuario;
		this.idAnimal = idAnimal;
		this.nombreAnimal = nombreAnimal;
		this.idEstado = idEstado;
		this.nombreEstado = nombreEstado;
	}

	public SolicitudDTO(Integer idSolicitud, LocalDateTime fechaSolicitud, String comentarios, Integer idUsuario,
			String nombreUsuario, String emailUsuario, Integer idAnimal, String nombreAnimal, Integer idEstado,
			String nombreEstado, Boolean pdfEnviado, LocalDateTime fechaEnvioPdf, String rutaPdfFirmado,
			LocalDateTime fechaSubidaPdfFirmado, Boolean cuestionarioHabilitado, Boolean cuestionarioCompletado,
			LocalDateTime fechaEnvioCuestionario, LocalDateTime fechaRespuestaCuestionario, String respuestasCuestionario,
			LocalDateTime fechaUltimoCambio) {
		this(idSolicitud, fechaSolicitud, comentarios, idUsuario, nombreUsuario, emailUsuario, idAnimal, nombreAnimal, idEstado, nombreEstado);
		this.pdfEnviado = pdfEnviado;
		this.fechaEnvioPdf = fechaEnvioPdf;
		this.rutaPdfFirmado = rutaPdfFirmado;
		this.fechaSubidaPdfFirmado = fechaSubidaPdfFirmado;
		this.cuestionarioHabilitado = cuestionarioHabilitado;
		this.cuestionarioCompletado = cuestionarioCompletado;
		this.fechaEnvioCuestionario = fechaEnvioCuestionario;
		this.fechaRespuestaCuestionario = fechaRespuestaCuestionario;
		this.respuestasCuestionario = respuestasCuestionario;
		this.fechaUltimoCambio = fechaUltimoCambio;
	}

	public SolicitudDTO(Integer idSolicitud, LocalDateTime fechaSolicitud, String comentarios, Integer idUsuario,
			String nombreUsuario, String emailUsuario, Integer idAnimal, String nombreAnimal, Integer idEstado,
			String nombreEstado, Boolean pdfEnviado, LocalDateTime fechaEnvioPdf, String rutaPdfFirmado,
			LocalDateTime fechaSubidaPdfFirmado, Boolean cuestionarioHabilitado, Boolean cuestionarioCompletado,
			LocalDateTime fechaEnvioCuestionario, LocalDateTime fechaRespuestaCuestionario, String respuestasCuestionario) {
		this(idSolicitud, fechaSolicitud, comentarios, idUsuario, nombreUsuario, emailUsuario, idAnimal, nombreAnimal,
				idEstado, nombreEstado, pdfEnviado, fechaEnvioPdf, rutaPdfFirmado, fechaSubidaPdfFirmado,
				cuestionarioHabilitado, cuestionarioCompletado, fechaEnvioCuestionario, fechaRespuestaCuestionario,
				respuestasCuestionario, fechaSolicitud);
	}

	public Integer getIdSolicitud() {
		return idSolicitud;
	}

	public void setIdSolicitud(Integer idSolicitud) {
		this.idSolicitud = idSolicitud;
	}

	public LocalDateTime getFechaSolicitud() {
		return fechaSolicitud;
	}

	public void setFechaSolicitud(LocalDateTime fechaSolicitud) {
		this.fechaSolicitud = fechaSolicitud;
	}

	public String getComentarios() {
		return comentarios;
	}

	public void setComentarios(String comentarios) {
		this.comentarios = comentarios;
	}

	public Integer getIdUsuario() {
		return idUsuario;
	}

	public void setIdUsuario(Integer idUsuario) {
		this.idUsuario = idUsuario;
	}

	public String getNombreUsuario() {
		return nombreUsuario;
	}

	public void setNombreUsuario(String nombreUsuario) {
		this.nombreUsuario = nombreUsuario;
	}

	public String getEmailUsuario() {
		return emailUsuario;
	}

	public void setEmailUsuario(String emailUsuario) {
		this.emailUsuario = emailUsuario;
	}

	public Integer getIdAnimal() {
		return idAnimal;
	}

	public void setIdAnimal(Integer idAnimal) {
		this.idAnimal = idAnimal;
	}

	public String getNombreAnimal() {
		return nombreAnimal;
	}

	public void setNombreAnimal(String nombreAnimal) {
		this.nombreAnimal = nombreAnimal;
	}

	public Integer getIdEstado() {
		return idEstado;
	}

	public void setIdEstado(Integer idEstado) {
		this.idEstado = idEstado;
	}

	public String getNombreEstado() {
		return nombreEstado;
	}

	public void setNombreEstado(String nombreEstado) {
		this.nombreEstado = nombreEstado;
	}
	public Boolean getPdfEnviado() { return pdfEnviado; }
	public void setPdfEnviado(Boolean pdfEnviado) { this.pdfEnviado = pdfEnviado; }
	public java.time.LocalDateTime getFechaEnvioPdf() { return fechaEnvioPdf; }
	public void setFechaEnvioPdf(java.time.LocalDateTime fechaEnvioPdf) { this.fechaEnvioPdf = fechaEnvioPdf; }
	public String getRutaPdfFirmado() { return rutaPdfFirmado; }
	public void setRutaPdfFirmado(String rutaPdfFirmado) { this.rutaPdfFirmado = rutaPdfFirmado; }
	public java.time.LocalDateTime getFechaSubidaPdfFirmado() { return fechaSubidaPdfFirmado; }
	public void setFechaSubidaPdfFirmado(java.time.LocalDateTime fechaSubidaPdfFirmado) { this.fechaSubidaPdfFirmado = fechaSubidaPdfFirmado; }
	public Boolean getCuestionarioHabilitado() { return cuestionarioHabilitado; }
	public void setCuestionarioHabilitado(Boolean cuestionarioHabilitado) { this.cuestionarioHabilitado = cuestionarioHabilitado; }
	public Boolean getCuestionarioCompletado() { return cuestionarioCompletado; }
	public void setCuestionarioCompletado(Boolean cuestionarioCompletado) { this.cuestionarioCompletado = cuestionarioCompletado; }
	public java.time.LocalDateTime getFechaEnvioCuestionario() { return fechaEnvioCuestionario; }
	public void setFechaEnvioCuestionario(java.time.LocalDateTime fechaEnvioCuestionario) { this.fechaEnvioCuestionario = fechaEnvioCuestionario; }
	public java.time.LocalDateTime getFechaRespuestaCuestionario() { return fechaRespuestaCuestionario; }
	public void setFechaRespuestaCuestionario(java.time.LocalDateTime fechaRespuestaCuestionario) { this.fechaRespuestaCuestionario = fechaRespuestaCuestionario; }
	public String getRespuestasCuestionario() { return respuestasCuestionario; }
	public void setRespuestasCuestionario(String respuestasCuestionario) { this.respuestasCuestionario = respuestasCuestionario; }

	public java.time.LocalDateTime getFechaUltimoCambio() { return fechaUltimoCambio; }
	public void setFechaUltimoCambio(java.time.LocalDateTime fechaUltimoCambio) { this.fechaUltimoCambio = fechaUltimoCambio; }

}
