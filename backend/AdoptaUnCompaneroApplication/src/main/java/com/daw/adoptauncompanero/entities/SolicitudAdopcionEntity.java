package com.daw.adoptauncompanero.entities;

import java.time.LocalDateTime;
import java.util.List;

import jakarta.persistence.*;

@Entity
@Table(name = "solicitudes_adopcion")
public class SolicitudAdopcionEntity {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	@Column(name = "id_solicitud")
	private Integer idSolicitud;

	@Column(name = "fecha_solicitud")
	private LocalDateTime fechaSolicitud;

	@Column(name = "comentarios", columnDefinition = "TEXT")
	private String comentarios;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "id_usuario", nullable = false)
	private UsuarioEntity usuario;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "id_animal", nullable = false)
	private AnimalEntity animal;

	@ManyToOne(fetch = FetchType.EAGER)
	@JoinColumn(name = "id_estado", nullable = false)
	private EstadoSolicitudEntity estado;

	@OneToMany(mappedBy = "solicitud", cascade = CascadeType.ALL)
	private List<HistorialEstadoSolicitudEntity> historial;

	@OneToMany(mappedBy = "solicitud", cascade = CascadeType.ALL)
	private List<CitaAdopcionEntity> citas;

	// =====================================================
	// PDF / DOCUMENTOS
	// =====================================================

	@Column(name = "pdf_enviado")
	private Boolean pdfEnviado = false;

	@Column(name = "fecha_envio_pdf")
	private LocalDateTime fechaEnvioPdf;

	@Column(name = "ruta_pdf_firmado")
	private String rutaPdfFirmado;

	@Column(name = "fecha_subida_pdf_firmado")
	private LocalDateTime fechaSubidaPdfFirmado;

	// =====================================================
	// CUESTIONARIO PREVIO A PDF FIRMADO
	// =====================================================

	@Column(name = "cuestionario_habilitado")
	private Boolean cuestionarioHabilitado = false;

	@Column(name = "cuestionario_completado")
	private Boolean cuestionarioCompletado = false;

	@Column(name = "fecha_envio_cuestionario")
	private LocalDateTime fechaEnvioCuestionario;

	@Column(name = "fecha_respuesta_cuestionario")
	private LocalDateTime fechaRespuestaCuestionario;

	@Column(name = "respuestas_cuestionario", columnDefinition = "TEXT")
	private String respuestasCuestionario;

	public SolicitudAdopcionEntity() {
	}

	public SolicitudAdopcionEntity(
			Integer idSolicitud,
			LocalDateTime fechaSolicitud,
			String comentarios,
			UsuarioEntity usuario,
			AnimalEntity animal,
			EstadoSolicitudEntity estado
	) {
		this.idSolicitud = idSolicitud;
		this.fechaSolicitud = fechaSolicitud;
		this.comentarios = comentarios;
		this.usuario = usuario;
		this.animal = animal;
		this.estado = estado;
		this.pdfEnviado = false;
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

	public UsuarioEntity getUsuario() {
		return usuario;
	}

	public void setUsuario(UsuarioEntity usuario) {
		this.usuario = usuario;
	}

	public AnimalEntity getAnimal() {
		return animal;
	}

	public void setAnimal(AnimalEntity animal) {
		this.animal = animal;
	}

	public EstadoSolicitudEntity getEstado() {
		return estado;
	}

	public void setEstado(EstadoSolicitudEntity estado) {
		this.estado = estado;
	}

	public List<HistorialEstadoSolicitudEntity> getHistorial() {
		return historial;
	}

	public void setHistorial(List<HistorialEstadoSolicitudEntity> historial) {
		this.historial = historial;
	}

	public List<CitaAdopcionEntity> getCitas() {
		return citas;
	}

	public void setCitas(List<CitaAdopcionEntity> citas) {
		this.citas = citas;
	}

	// =====================================================
	// GETTERS / SETTERS PDF
	// =====================================================

	public Boolean getPdfEnviado() {
		return pdfEnviado;
	}

	public void setPdfEnviado(Boolean pdfEnviado) {
		this.pdfEnviado = pdfEnviado;
	}

	public LocalDateTime getFechaEnvioPdf() {
		return fechaEnvioPdf;
	}

	public void setFechaEnvioPdf(LocalDateTime fechaEnvioPdf) {
		this.fechaEnvioPdf = fechaEnvioPdf;
	}

	public String getRutaPdfFirmado() {
		return rutaPdfFirmado;
	}

	public void setRutaPdfFirmado(String rutaPdfFirmado) {
		this.rutaPdfFirmado = rutaPdfFirmado;
	}

	public LocalDateTime getFechaSubidaPdfFirmado() {
		return fechaSubidaPdfFirmado;
	}

	public void setFechaSubidaPdfFirmado(LocalDateTime fechaSubidaPdfFirmado) {
		this.fechaSubidaPdfFirmado = fechaSubidaPdfFirmado;
	}

	public Boolean getCuestionarioHabilitado() {
		return cuestionarioHabilitado;
	}

	public void setCuestionarioHabilitado(Boolean cuestionarioHabilitado) {
		this.cuestionarioHabilitado = cuestionarioHabilitado;
	}

	public Boolean getCuestionarioCompletado() {
		return cuestionarioCompletado;
	}

	public void setCuestionarioCompletado(Boolean cuestionarioCompletado) {
		this.cuestionarioCompletado = cuestionarioCompletado;
	}

	public LocalDateTime getFechaEnvioCuestionario() {
		return fechaEnvioCuestionario;
	}

	public void setFechaEnvioCuestionario(LocalDateTime fechaEnvioCuestionario) {
		this.fechaEnvioCuestionario = fechaEnvioCuestionario;
	}

	public LocalDateTime getFechaRespuestaCuestionario() {
		return fechaRespuestaCuestionario;
	}

	public void setFechaRespuestaCuestionario(LocalDateTime fechaRespuestaCuestionario) {
		this.fechaRespuestaCuestionario = fechaRespuestaCuestionario;
	}

	public String getRespuestasCuestionario() {
		return respuestasCuestionario;
	}

	public void setRespuestasCuestionario(String respuestasCuestionario) {
		this.respuestasCuestionario = respuestasCuestionario;
	}

	// =====================================================
	// MÉTODOS AUXILIARES
	// =====================================================

	public String getNombre() {
		if (usuario != null) {
			return usuario.getNombre();
		}

		return null;
	}

	public String getEmail() {
		if (usuario != null) {
			return usuario.getEmail();
		}

		return null;
	}

	public Object getFechaCreacion() {
		return fechaSolicitud;
	}
}