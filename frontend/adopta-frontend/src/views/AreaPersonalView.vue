<!--
  ===========================================================
  ÁREA PERSONAL
  Perfil del usuario + solicitud de citas veterinarias.
  ===========================================================
-->
<script setup>
import { computed, onMounted, ref, watch } from 'vue'
import { usuarioService } from '@/services/usuarioService'
import { citaService } from '@/services/citaService'
import api from '@/services/api'
import { chatService } from '@/services/chatService'
import { authStore } from '@/stores/auth'
import {
  construirTelefono,
  limpiarNumeroTelefono,
  paisesTelefono,
  separarTelefono
} from '@/utils/paisesTelefono'

const usuario = ref({
  idUsuario: null,
  nombre: '',
  email: '',
  telefono: '',
  telefonoPais: '+34',
  telefonoNumero: '',
  direccion: ''
})

const editando = ref(false)
const cargando = ref(true)
const mensaje = ref(null)
const perfilComunidad = ref({ nombrePublico: '', fotoPerfil: '', biografia: '' })
const perfilArchivo = ref(null)
const avataresComunidad = ['🐶','🐱','🐰','🐦','🐹','🐾','🦊','🐼','🐨','🦁','🐯','🐸']

const esMensajeComunidad = computed(() => {
  const texto = String(mensaje.value?.texto || '').toLowerCase()
  return texto.includes('comunidad') || texto.includes('nombre público') || texto.includes('nombre publico')
})

const especialistas = ref([])
const misCitas = ref([])
const cargandoCitas = ref(false)
const enviandoCita = ref(false)
const mensajeCita = ref(null)
const agendaDisponible = ref([])
const cargandoAgenda = ref(false)
const slotSeleccionado = ref(null)
const semanaClienteActiva = ref(0)
const citaCancelando = ref(null)
const motivoCancelacionCliente = ref('')

const citaForm = ref({
  idEspecialista: '',
  fecha: '',
  hora: '',
  nombreMascota: '',
  especieMascota: '',
  edadMascota: '',
  sexoMascota: '',
  pesoMascota: '',
  motivoConsulta: '',
  sintomas: '',
  historialMedico: '',
  preferenciaHoraria: '',
  observaciones: ''
})

const especiesMascota = [
  'Perro',
  'Gato',
  'Conejo',
  'Ave',
  'Roedor',
  'Otro'
]

const motivosConsulta = [
  'Revisión general',
  'Vacunación o desparasitación',
  'Problemas digestivos',
  'Piel, pelo o alergias',
  'Comportamiento o adaptación',
  'Nutrición y peso',
  'Dolor o cojera',
  'Otro motivo'
]

const paisSeleccionado = computed(() => {
  return paisesTelefono.find((p) => p.prefijo === usuario.value.telefonoPais) || paisesTelefono[0]
})

const telefonoCompleto = computed(() => {
  return construirTelefono(
    usuario.value.telefonoPais,
    usuario.value.telefonoNumero
  )
})

const aplicarTelefono = (telefono) => {
  const separado = separarTelefono(telefono)

  usuario.value.telefonoPais = separado.prefijo
  usuario.value.telefonoNumero = separado.numero
  usuario.value.telefono = construirTelefono(separado.prefijo, separado.numero)
}

const obtenerMensajeError = (e, fallback = 'Ha ocurrido un error.') => {
  return (
    e?.response?.data?.mensaje ||
    e?.response?.data?.error ||
    e?.response?.data?.message ||
    e?.mensajeSeguro ||
    fallback
  )
}

const cargarPerfil = async () => {
  cargando.value = true

  try {
    const resp = await api.get('/api/me')

    if (resp.data.autenticado) {
      usuario.value.idUsuario = resp.data.idUsuario
      usuario.value.nombre = resp.data.nombre || ''
      usuario.value.email = resp.data.email || ''
      usuario.value.direccion = resp.data.direccion || ''
      aplicarTelefono(resp.data.telefono || '')
      try {
        const foroResp = await chatService.me()
        perfilComunidad.value = {
          nombrePublico: foroResp.data?.nombrePublico || resp.data.nombre || '',
          fotoPerfil: foroResp.data?.fotoPerfil || '',
          biografia: foroResp.data?.biografia || ''
        }
      } catch {
        perfilComunidad.value.nombrePublico = resp.data.nombre || ''
      }
    } else {
      mensaje.value = { tipo: 'error', texto: 'No estás autenticado.' }
    }
  } catch {
    mensaje.value = { tipo: 'error', texto: 'Error cargando tus datos.' }
  } finally {
    cargando.value = false
  }
}

const cargarEspecialistas = async () => {
  try {
    const resp = await citaService.listarEspecialistas()
    const lista = Array.isArray(resp.data) ? resp.data : []
    especialistas.value = lista.filter((e) => e?.activo !== false && e?.activo !== 0 && e?.visible !== false && e?.visible !== 0)
  } catch {
    especialistas.value = []
  }
}

const normalizarCita = (c) => ({
  idCita: c.idCita || c.id_cita || c.id,
  fechaCita: c.fechaCita || c.fecha_cita || '',
  lugar: c.lugar || '',
  observaciones: c.observaciones || '',
  estado: c.estado || 'PENDIENTE',
  tipoCita: c.tipoCita || c.tipo_cita || 'VETERINARIA',
  nombreMascota: c.nombreMascota || c.nombre_mascota || c.nombreAnimal || c.nombre_animal || 'Mascota',
  especieMascota: c.especieMascota || c.especie_mascota || '',
  motivoConsulta: c.motivoConsulta || c.motivo_consulta || '',
  nombreEspecialista: c.nombreEspecialista || c.nombre_especialista || 'Especialista pendiente',
  especialidad: c.especialidad || '',
  tipoEspecialista: c.tipoEspecialista || c.tipo_especialista || '',
  sintomas: c.sintomas || '',
  historialMedico: c.historialMedico || c.historial_medico || '',
  preferenciaHoraria: c.preferenciaHoraria || c.preferencia_horaria || '',
  motivoCancelacion: c.motivoCancelacion || c.motivo_cancelacion || '',
  canceladaPor: c.canceladaPor || c.cancelada_por || '',
  fechaCancelacion: c.fechaCancelacion || c.fecha_cancelacion || ''
})

const cargarMisCitas = async () => {
  try {
    cargandoCitas.value = true
    const resp = await citaService.listarMias()

    misCitas.value = Array.isArray(resp.data)
      ? resp.data.map(normalizarCita)
      : []
  } catch {
    misCitas.value = []
  } finally {
    cargandoCitas.value = false
  }
}

onMounted(async () => {
  await cargarPerfil()
  await Promise.all([
    cargarEspecialistas(),
    cargarMisCitas()
  ])
})

const guardar = async () => {
  if (!usuario.value.idUsuario) {
    mensaje.value = { tipo: 'error', texto: 'No se puede guardar: usuario no identificado.' }
    return
  }

  if (!usuario.value.nombre.trim()) {
    mensaje.value = { tipo: 'error', texto: 'El nombre es obligatorio.' }
    return
  }

  const numero = limpiarNumeroTelefono(usuario.value.telefonoNumero)

  if (numero && (numero.length < 6 || numero.length > 18)) {
    mensaje.value = { tipo: 'error', texto: 'Introduce un número de teléfono válido.' }
    return
  }

  try {
    const telefonoFinal = telefonoCompleto.value

    await usuarioService.actualizarDatos(
      usuario.value.idUsuario,
      usuario.value.nombre.trim(),
      telefonoFinal,
      usuario.value.direccion.trim()
    )

    mensaje.value = { tipo: 'ok', texto: 'Datos actualizados correctamente.' }
    editando.value = false

    await cargarPerfil()
  } catch (e) {
    mensaje.value = {
      tipo: 'error',
      texto: obtenerMensajeError(e, 'No se pudieron guardar los cambios.')
    }
  }
}

const cancelar = async () => {
  editando.value = false
  await cargarPerfil()
  mensaje.value = null
}


const esEmojiAvatar = (valor) => {
  const v = String(valor || '').trim()
  return avataresComunidad.includes(v) || /^[\p{Emoji_Presentation}\p{Extended_Pictographic}](?:\uFE0F)?$/u.test(v)
}

const avatarComunidadUrl = computed(() => {
  const foto = String(perfilComunidad.value.fotoPerfil || '').trim()
  return foto && !esEmojiAvatar(foto) ? urlAdjunto(foto) : ''
})

const avatarComunidadMarca = computed(() => {
  const foto = String(perfilComunidad.value.fotoPerfil || '').trim()
  return esEmojiAvatar(foto) ? foto : '🐾'
})

const elegirEmojiComunidad = (emoji) => {
  perfilComunidad.value.fotoPerfil = emoji
  perfilArchivo.value = null
}

const quitarAvatarComunidad = () => {
  perfilComunidad.value.fotoPerfil = ''
  perfilArchivo.value = null
}

const soltarFotoComunidad = async (event) => {
  const f = event.dataTransfer?.files?.[0]
  await subirFotoComunidad({ target: { files: f ? [f] : [], value: '' } })
}

const subirFotoComunidad = async (event) => {
  const f = event.target.files?.[0]
  if (!f) return
  if (!f.type?.startsWith('image/')) {
    mensaje.value = { tipo: 'error', texto: 'Selecciona una imagen válida.' }
    event.target.value = ''
    return
  }
  if (f.size > 3 * 1024 * 1024) {
    mensaje.value = { tipo: 'error', texto: 'La foto no puede superar 3MB.' }
    event.target.value = ''
    return
  }
  try {
    perfilArchivo.value = f
    const resp = await chatService.subirArchivo(f)
    perfilComunidad.value.fotoPerfil = resp.data?.url || ''
  } catch (e) {
    mensaje.value = { tipo: 'error', texto: obtenerMensajeError(e, 'No se pudo subir la foto.') }
  }
}

const guardarPerfilComunidad = async () => {
  try {
    const resp = await chatService.actualizarPerfil({
      nombrePublico: perfilComunidad.value.nombrePublico,
      fotoPerfil: perfilComunidad.value.fotoPerfil,
      biografia: perfilComunidad.value.biografia
    })
    perfilComunidad.value = {
      nombrePublico: Object.prototype.hasOwnProperty.call(resp.data || {}, 'nombrePublico') ? (resp.data?.nombrePublico || '') : perfilComunidad.value.nombrePublico,
      fotoPerfil: Object.prototype.hasOwnProperty.call(resp.data || {}, 'fotoPerfil') ? (resp.data?.fotoPerfil || '') : perfilComunidad.value.fotoPerfil,
      biografia: Object.prototype.hasOwnProperty.call(resp.data || {}, 'biografia') ? (resp.data?.biografia || '') : perfilComunidad.value.biografia
    }
    if (authStore && typeof authStore.actualizarPerfil === 'function') {
      authStore.actualizarPerfil({
        nombre: perfilComunidad.value.nombrePublico || usuario.value.nombre,
        fotoPerfil: perfilComunidad.value.fotoPerfil
      })
    }
    mensaje.value = { tipo: 'ok', texto: 'Perfil de comunidad actualizado correctamente.' }
  } catch (e) {
    mensaje.value = { tipo: 'error', texto: obtenerMensajeError(e, 'No se pudo guardar el perfil de comunidad.') }
  }
}

const urlAdjunto = (url = '') => {
  const u = String(url || '')
  if (!u) return ''
  if (u.startsWith('http')) return u
  if (u.startsWith('/uploads')) return `http://localhost:8080${u}`
  return u
}

const especialistaSeleccionado = computed(() => {
  return especialistas.value.find((e) => Number(e.idEspecialista) === Number(citaForm.value.idEspecialista)) || null
})

const citasActivasCliente = computed(() => misCitas.value.filter((c) => String(c.estado || '').toUpperCase() !== 'CANCELADA'))
const citasCanceladasCliente = computed(() => misCitas.value.filter((c) => String(c.estado || '').toUpperCase() === 'CANCELADA'))
const puedeCancelarCita = (cita) => ['PROGRAMADA','SOLICITADA','PENDIENTE'].includes(String(cita.estado || '').toUpperCase())


const agendaClienteVisible = computed(() => {
  const inicio = semanaClienteActiva.value * 7
  return agendaDisponible.value.slice(inicio, inicio + 7)
})

const tituloSemanaCliente = computed(() => {
  if (!agendaClienteVisible.value.length) return 'Semana disponible'
  const primero = agendaClienteVisible.value[0]
  const ultimo = agendaClienteVisible.value[agendaClienteVisible.value.length - 1]
  return `Semana ${semanaClienteActiva.value + 1}: ${primero.titulo} - ${ultimo.titulo}`
})

const cambiarSemanaCliente = (direccion) => {
  semanaClienteActiva.value = Math.min(1, Math.max(0, semanaClienteActiva.value + direccion))
  slotSeleccionado.value = null
  citaForm.value.fecha = ''
  citaForm.value.hora = ''
}

const cargarDisponibilidadEspecialista = async () => {
  agendaDisponible.value = []
  semanaClienteActiva.value = 0
  slotSeleccionado.value = null
  citaForm.value.fecha = ''
  citaForm.value.hora = ''

  if (!citaForm.value.idEspecialista) return

  try {
    cargandoAgenda.value = true
    const resp = await citaService.disponibilidadEspecialista(citaForm.value.idEspecialista, '', { publico: true })
    agendaDisponible.value = Array.isArray(resp.data) ? resp.data : []
  } catch (e) {
    mensajeCita.value = { tipo: 'error', texto: obtenerMensajeError(e, 'No se pudo cargar la agenda disponible.') }
  } finally {
    cargandoAgenda.value = false
  }
}

watch(() => citaForm.value.idEspecialista, cargarDisponibilidadEspecialista)

const seleccionarSlotCita = (dia, slot) => {
  if (!slot?.disponible) return
  slotSeleccionado.value = { dia, slot }
  citaForm.value.fecha = dia.fecha
  citaForm.value.hora = slot.hora
}

const combinarFechaHoraCita = () => {
  if (slotSeleccionado.value?.slot?.inicio) return slotSeleccionado.value.slot.inicio
  if (!citaForm.value.fecha || !citaForm.value.hora) return null
  return `${citaForm.value.fecha}T${citaForm.value.hora}:00`
}

const etiquetaSlot = (slot) => {
  if (slot.estado === 'RESERVADA') return 'Reservada'
  if (slot.estado === 'BLOQUEADA') return 'No disponible'
  return 'Disponible'
}

const esMensajeHorario = computed(() => mensajeCita.value?.tipo === 'error' && String(mensajeCita.value?.texto || '').includes('hora disponible'))

const soloNumerosDecimal = (campo) => {
  citaForm.value[campo] = String(citaForm.value[campo] || '')
    .replace(',', '.')
    .replace(/[^0-9.]/g, '')
    .replace(/(\..*)\./g, '$1')
}

const limpiarFormularioCita = () => {
  citaForm.value = {
    idEspecialista: '',
    fecha: '',
    hora: '',
    nombreMascota: '',
    especieMascota: '',
    edadMascota: '',
    sexoMascota: '',
    pesoMascota: '',
    motivoConsulta: '',
    sintomas: '',
    historialMedico: '',
    preferenciaHoraria: '',
    observaciones: ''
  }
}

const solicitarCitaVeterinaria = async () => {
  mensajeCita.value = null

  if (!citaForm.value.idEspecialista) {
    mensajeCita.value = { tipo: 'error', texto: 'Selecciona un veterinario o especialista.' }
    return
  }

  if (!combinarFechaHoraCita()) {
    mensajeCita.value = { tipo: 'error', texto: 'Selecciona una hora disponible en el calendario.' }
    return
  }

  if (!citaForm.value.nombreMascota.trim() || !citaForm.value.especieMascota.trim()) {
    mensajeCita.value = { tipo: 'error', texto: 'Indica el nombre y la especie de tu mascota.' }
    return
  }

  if (!citaForm.value.motivoConsulta.trim()) {
    mensajeCita.value = { tipo: 'error', texto: 'Indica el motivo principal de la consulta.' }
    return
  }

  try {
    enviandoCita.value = true

    await citaService.solicitarVeterinaria({
      idEspecialista: Number(citaForm.value.idEspecialista),
      fechaCita: combinarFechaHoraCita(),
      lugar: 'Centro veterinario colaborador',
      nombreMascota: citaForm.value.nombreMascota.trim(),
      especieMascota: citaForm.value.especieMascota.trim(),
      edadMascota: citaForm.value.edadMascota.trim(),
      sexoMascota: citaForm.value.sexoMascota.trim(),
      pesoMascota: citaForm.value.pesoMascota.trim(),
      motivoConsulta: citaForm.value.motivoConsulta.trim(),
      sintomas: citaForm.value.sintomas.trim(),
      historialMedico: citaForm.value.historialMedico.trim(),
      preferenciaHoraria: citaForm.value.preferenciaHoraria.trim(),
      observaciones: citaForm.value.observaciones.trim()
    })

    mensajeCita.value = {
      tipo: 'ok',
      texto: 'Cita reservada correctamente. Revisa tu correo: te enviamos el resguardo en PDF.'
    }

    limpiarFormularioCita()
    agendaDisponible.value = []
    slotSeleccionado.value = null
    await cargarMisCitas()
  } catch (e) {
    mensajeCita.value = {
      tipo: 'error',
      texto: obtenerMensajeError(e, 'No se pudo solicitar la cita.')
    }
  } finally {
    enviandoCita.value = false
  }
}

const abrirCancelarCitaCliente = (cita) => {
  citaCancelando.value = cita
  motivoCancelacionCliente.value = ''
}

const cerrarCancelarCitaCliente = () => {
  citaCancelando.value = null
  motivoCancelacionCliente.value = ''
}

const confirmarCancelarCitaCliente = async () => {
  if (!citaCancelando.value) return
  if (motivoCancelacionCliente.value.trim().length < 8) {
    mensajeCita.value = { tipo: 'error', texto: 'Escribe el motivo de cancelación para avisar al veterinario o especialista.' }
    return
  }
  try {
    enviandoCita.value = true
    mensajeCita.value = null
    await citaService.cancelarCitaCliente(citaCancelando.value.idCita, motivoCancelacionCliente.value.trim())
    mensajeCita.value = { tipo: 'ok', texto: 'Cita cancelada correctamente. La hora queda libre y el profesional queda avisado.' }
    cerrarCancelarCitaCliente()
    await cargarMisCitas()
    if (citaForm.value.idEspecialista) await cargarDisponibilidadEspecialista()
  } catch (e) {
    mensajeCita.value = { tipo: 'error', texto: obtenerMensajeError(e, 'No se pudo cancelar la cita.') }
  } finally {
    enviandoCita.value = false
  }
}

const formatearFecha = (fecha) => {
  if (!fecha) return 'Sin fecha'

  try {
    return new Date(fecha).toLocaleString('es-ES')
  } catch {
    return fecha
  }
}

const claseEstadoCita = (estado) => {
  if (estado === 'PENDIENTE') return 'badge-pendiente'
  if (estado === 'PROGRAMADA') return 'badge-programada'
  if (estado === 'COMPLETADA') return 'badge-completada'
  if (estado === 'CANCELADA') return 'badge-cancelada'
  return 'badge-default'
}
</script>

<template>
  <div class="area-page">
    <div class="container my-4">
      <section class="area-hero mb-4">
        <div>
          <span>Área personal</span>
          <h1>Mi cuenta y mis citas</h1>
          <p>
            Gestiona tus datos, solicita ayuda veterinaria o especializada y revisa tus próximas citas.
          </p>
        </div>
      </section>

      <div
        v-if="mensaje && !esMensajeComunidad"
        :class="mensaje.tipo === 'ok' ? 'mensaje-ok' : 'mensaje-error'"
      >
        {{ mensaje.texto }}
      </div>

      <div
        v-if="cargando"
        class="text-center my-4"
      >
        <div class="spinner-border text-success"></div>
      </div>

      <div
        v-else
        class="profile-card mb-4"
      >
        <div class="profile-card-header">
          <div>
            <h2>Datos personales</h2>
            <p>Estos datos ayudan al equipo a contactar contigo correctamente.</p>
          </div>
        </div>

        <form @submit.prevent="guardar">
          <div class="row g-3">
            <div class="col-md-6">
              <label class="form-label">Email no editable</label>
              <input
                :value="usuario.email"
                type="email"
                class="form-control"
                disabled
              />
            </div>

            <div class="col-md-6">
              <label class="form-label">Nombre</label>
              <input
                v-model.trim="usuario.nombre"
                type="text"
                class="form-control"
                :disabled="!editando"
                required
              />
            </div>

            <div class="col-md-6">
              <label class="form-label">Teléfono</label>

              <div
                v-if="editando"
                class="telefono-grid"
              >
                <select
                  v-model="usuario.telefonoPais"
                  class="form-select"
                  aria-label="País del teléfono"
                >
                  <option
                    v-for="pais in paisesTelefono"
                    :key="pais.codigo"
                    :value="pais.prefijo"
                  >
                    {{ pais.nombre }} {{ pais.prefijo }}
                  </option>
                </select>

                <input
                  v-model="usuario.telefonoNumero"
                  type="tel"
                  class="form-control"
                  :placeholder="paisSeleccionado.ejemplo"
                  inputmode="tel"
                />
              </div>

              <input
                v-else
                :value="usuario.telefono || 'No indicado'"
                type="tel"
                class="form-control"
                disabled
              />

              <small
                v-if="editando"
                class="text-muted"
              >
                Se guardará como: {{ telefonoCompleto || 'sin teléfono' }}
              </small>
            </div>

            <div class="col-md-6">
              <label class="form-label">Dirección</label>
              <input
                v-model.trim="usuario.direccion"
                type="text"
                class="form-control"
                :disabled="!editando"
              />
            </div>
          </div>

          <div class="d-flex gap-2 mt-3">
            <button
              v-if="!editando"
              type="button"
              class="btn-primario"
              @click="editando = true"
            >
              Editar
            </button>

            <button
              v-else
              type="submit"
              class="btn-primario"
            >
              Guardar
            </button>

            <button
              v-if="editando"
              type="button"
              class="btn btn-secondary"
              @click="cancelar"
            >
              Cancelar
            </button>
          </div>
        </form>
      </div>


      <div
        v-if="mensaje && esMensajeComunidad"
        :class="mensaje.tipo === 'ok' ? 'mensaje-ok comunidad-alerta' : 'mensaje-error comunidad-alerta'"
      >
        {{ mensaje.texto }}
      </div>

      <section class="profile-card mb-4 comunidad-profile-card">
        <div class="profile-card-header">
          <div>
            <h2>Perfil de Comunidad</h2>
            <p>Este nombre y avatar aparecen en el chat general, privados y soporte. Puedes usar foto o emoji.</p>
          </div>
          <div class="community-avatar-preview">
            <img v-if="avatarComunidadUrl" :src="avatarComunidadUrl" alt="Foto comunidad" />
            <span v-else>{{ avatarComunidadMarca }}</span>
          </div>
        </div>

        <div class="row g-3">
          <div class="col-md-6">
            <label class="form-label">Nombre público</label>
            <input v-model.trim="perfilComunidad.nombrePublico" class="form-control" maxlength="80" />
          </div>
          <div class="col-12">
            <div class="avatar-choice-grid">
              <div class="avatar-choice-card">
                <label class="form-label">Agregar foto</label>
                <label class="drop-zone image-drop-zone" @dragover.prevent @drop.prevent="soltarFotoComunidad">
                  <input type="file" accept="image/*" @change="subirFotoComunidad" />
                  <span>{{ perfilArchivo ? `Foto lista: ${perfilArchivo.name}` : 'Arrastra una imagen aquí o haz clic para subirla' }}</span>
                </label>
                <small>Se usará como imagen circular en comunidad.</small>
              </div>
              <div class="avatar-choice-card">
                <label class="form-label">O elegir emoji</label>
                <div class="emoji-avatar-grid">
                  <button
                    v-for="emoji in avataresComunidad"
                    :key="emoji"
                    type="button"
                    class="emoji-avatar-btn"
                    :class="{ active: perfilComunidad.fotoPerfil === emoji }"
                    @click="elegirEmojiComunidad(emoji)"
                  >{{ emoji }}</button>
                </div>
                <small>Perfecto si no quieres subir una foto.</small>
              </div>
            </div>
            <button type="button" class="btn btn-sm btn-outline-secondary mt-2" @click="quitarAvatarComunidad">Quitar avatar</button>
          </div>
          <div class="col-12">
            <label class="form-label">Biografía breve</label>
            <textarea v-model.trim="perfilComunidad.biografia" class="form-control" maxlength="255" rows="3" placeholder="Cuenta algo breve para la comunidad..."></textarea>
          </div>
        </div>

        <button type="button" class="btn-primario mt-3" @click="guardarPerfilComunidad">
          Guardar perfil de comunidad
        </button>
      </section>

      <section class="citas-layout mb-4">
        <div class="cita-form-card">
          <div class="section-title">
            <span>Veterinarios y especialistas</span>
            <h2>Solicitar una cita</h2>
            <p>
              Escoge un profesional, describe a tu mascota y explica qué necesita. El equipo revisará la petición.
            </p>
          </div>

          <div
            v-if="mensajeCita && !esMensajeHorario"
            :class="mensajeCita.tipo === 'ok' ? 'mensaje-ok' : 'mensaje-error'"
          >
            {{ mensajeCita.texto }}
          </div>

          <form @submit.prevent="solicitarCitaVeterinaria">
            <div class="row g-3">
              <div class="col-12">
                <label class="form-label">Especialista</label>
                <select
                  v-model="citaForm.idEspecialista"
                  class="form-select"
                  required
                >
                  <option value="">Selecciona veterinario o especialista</option>
                  <option
                    v-for="esp in especialistas"
                    :key="esp.idEspecialista"
                    :value="esp.idEspecialista"
                  >
                    {{ esp.nombre }} · {{ esp.especialidad }}
                  </option>
                </select>
              </div>

              <div
                v-if="especialistaSeleccionado"
                class="col-12"
              >
                <div class="especialista-preview">
                  <strong>{{ especialistaSeleccionado.nombre }}</strong>
                  <span>{{ especialistaSeleccionado.tipo }} · {{ especialistaSeleccionado.especialidad }}</span>
                  <p>{{ especialistaSeleccionado.descripcion }}</p>
                </div>
              </div>

              <div class="col-12">
                <div class="cliente-agenda-card">
                  <div class="cliente-agenda-head">
                    <div>
                      <label class="form-label mb-1">Horario disponible</label>
                      <p>Elige una semana y reserva solo una franja libre. Las horas ocupadas se muestran sin datos de otros clientes.</p>
                    </div>
                    <span v-if="slotSeleccionado" class="slot-elegido">
                      {{ slotSeleccionado.dia.titulo }} · {{ slotSeleccionado.slot.hora }}
                    </span>
                  </div>

                  <div v-if="citaForm.idEspecialista" class="cliente-week-toolbar">
                    <button type="button" class="btn btn-sm btn-outline-success" :disabled="semanaClienteActiva === 0" @click="cambiarSemanaCliente(-1)">
                      <i class="bi bi-chevron-left"></i> Semana 1
                    </button>
                    <strong>{{ tituloSemanaCliente }}</strong>
                    <button type="button" class="btn btn-sm btn-outline-success" :disabled="semanaClienteActiva === 1" @click="cambiarSemanaCliente(1)">
                      Semana 2 <i class="bi bi-chevron-right"></i>
                    </button>
                  </div>

                  <div v-if="!citaForm.idEspecialista" class="empty-citas">
                    Selecciona primero un veterinario o especialista.
                  </div>
                  <div v-else-if="cargandoAgenda" class="text-muted">Cargando horarios libres...</div>
                  <div v-else class="cliente-agenda-grid">
                    <div v-for="dia in agendaClienteVisible" :key="dia.fecha" class="cliente-dia">
                      <strong>{{ dia.titulo }}</strong>
                      <small>{{ dia.disponibles }} libres</small>
                      <button
                        v-for="slot in dia.slots"
                        :key="slot.inicio"
                        type="button"
                        class="cliente-slot"
                        :class="{
                          libre: slot.disponible,
                          reservada: slot.estado === 'RESERVADA',
                          bloqueada: slot.estado === 'BLOQUEADA',
                          selected: slotSeleccionado?.slot?.inicio === slot.inicio
                        }"
                        :disabled="!slot.disponible"
                        @click="seleccionarSlotCita(dia, slot)"
                      >
                        <span>{{ slot.hora }}</span>
                        <small>{{ etiquetaSlot(slot) }}</small>
                      </button>
                    </div>
                  </div>

                  <div v-if="esMensajeHorario" class="mensaje-error calendario-error mt-3">
                    {{ mensajeCita.texto }}
                  </div>
                </div>
              </div>

              <div class="col-md-6">
                <label class="form-label">Nombre de tu mascota</label>
                <input
                  v-model.trim="citaForm.nombreMascota"
                  type="text"
                  class="form-control"
                  required
                />
              </div>

              <div class="col-md-6">
                <label class="form-label">Especie</label>
                <select
                  v-model="citaForm.especieMascota"
                  class="form-select"
                  required
                >
                  <option value="">Selecciona especie</option>
                  <option
                    v-for="especie in especiesMascota"
                    :key="especie"
                    :value="especie"
                  >
                    {{ especie }}
                  </option>
                </select>
              </div>

              <div class="col-md-4">
                <label class="form-label">Edad aproximada</label>
                <input
                  v-model.trim="citaForm.edadMascota"
                  type="number"
                  min="0"
                  step="1"
                  inputmode="numeric"
                  class="form-control"
                  placeholder="Ej: 3"
                  @input="soloNumerosDecimal('edadMascota')"
                />
              </div>

              <div class="col-md-4">
                <label class="form-label">Sexo</label>
                <select
                  v-model="citaForm.sexoMascota"
                  class="form-select"
                >
                  <option value="">No indicado</option>
                  <option value="Macho">Macho</option>
                  <option value="Hembra">Hembra</option>
                </select>
              </div>

              <div class="col-md-4">
                <label class="form-label">Peso aproximado</label>
                <input
                  v-model.trim="citaForm.pesoMascota"
                  type="number"
                  min="0"
                  step="0.1"
                  inputmode="decimal"
                  class="form-control"
                  placeholder="Ej: 12"
                  @input="soloNumerosDecimal('pesoMascota')"
                />
              </div>

              <div class="col-12">
                <label class="form-label">Motivo de la consulta</label>
                <select
                  v-model="citaForm.motivoConsulta"
                  class="form-select"
                  required
                >
                  <option value="">Selecciona motivo</option>
                  <option
                    v-for="motivo in motivosConsulta"
                    :key="motivo"
                    :value="motivo"
                  >
                    {{ motivo }}
                  </option>
                </select>
              </div>

              <div class="col-12">
                <label class="form-label">Síntomas o explicación</label>
                <textarea
                  v-model.trim="citaForm.sintomas"
                  class="form-control"
                  rows="3"
                  placeholder="Describe qué ocurre, desde cuándo y cualquier cambio importante."
                ></textarea>
              </div>

              <div class="col-12">
                <label class="form-label">Historial médico relevante</label>
                <textarea
                  v-model.trim="citaForm.historialMedico"
                  class="form-control"
                  rows="2"
                  placeholder="Vacunas, medicación, enfermedades previas, alergias..."
                ></textarea>
              </div>

              <div class="col-12">
                <label class="form-label">Preferencia horaria u observaciones</label>
                <input
                  v-model.trim="citaForm.preferenciaHoraria"
                  type="text"
                  class="form-control"
                  placeholder="Ej: tardes, mejor lunes o miércoles..."
                />
              </div>
            </div>

            <button
              type="submit"
              class="btn-primario w-100 mt-3"
              :disabled="enviandoCita"
            >
              {{ enviandoCita ? 'Enviando solicitud...' : 'Solicitar cita' }}
            </button>
          </form>
        </div>

        <div class="mis-citas-card">
          <div class="section-title">
            <span>Seguimiento</span>
            <h2>Mis citas</h2>
            <p>Consulta tus citas veterinarias y de adopción.</p>
          </div>

          <div
            v-if="cargandoCitas"
            class="text-muted"
          >
            Cargando citas...
          </div>

          <div
            v-else-if="citasActivasCliente.length === 0"
            class="empty-citas"
          >
            Todavía no tienes citas registradas.
          </div>

          <div
            v-else
            class="cita-list"
          >
            <article
              v-for="cita in citasActivasCliente"
              :key="cita.idCita"
              class="cita-client-card"
            >
              <div class="cita-client-head">
                <div>
                  <strong>{{ cita.nombreMascota }}</strong>
                  <span>{{ cita.nombreEspecialista }}</span>
                </div>
                <em :class="claseEstadoCita(cita.estado)">{{ cita.estado }}</em>
              </div>

              <p>{{ cita.motivoConsulta || cita.observaciones || 'Cita programada' }}</p>

              <small>{{ formatearFecha(cita.fechaCita) }}</small>
              <button
                v-if="puedeCancelarCita(cita)"
                type="button"
                class="btn btn-sm btn-outline-danger mt-2"
                @click="abrirCancelarCitaCliente(cita)"
              >
                Cancelar cita
              </button>
            </article>
          </div>

          <div class="section-title mt-4">
            <span>Historial temporal</span>
            <h2>Citas canceladas</h2>
            <p>Se muestran durante 24 horas con el motivo de cancelación.</p>
          </div>

          <div v-if="citasCanceladasCliente.length === 0" class="empty-citas">
            No tienes citas canceladas recientes.
          </div>
          <div v-else class="cita-list canceladas-cliente-list">
            <article
              v-for="cita in citasCanceladasCliente"
              :key="`cancelada-${cita.idCita}`"
              class="cita-client-card cita-cancelada-cliente"
            >
              <div class="cita-client-head">
                <div>
                  <strong>{{ cita.nombreMascota }}</strong>
                  <span>{{ cita.nombreEspecialista }}</span>
                </div>
                <em class="badge-cancelada">CANCELADA</em>
              </div>
              <p><strong>Motivo:</strong> {{ cita.motivoCancelacion || cita.observaciones || 'Sin motivo registrado' }}</p>
              <small>{{ formatearFecha(cita.fechaCita) }}</small>
            </article>
          </div>
        </div>
      </section>

      <div v-if="citaCancelando" class="modal-cancelacion-cita" @click.self="cerrarCancelarCitaCliente">
        <div class="modal-cancelacion-cita-card">
          <h2>Cancelar cita</h2>
          <p>Cuéntanos el motivo. Se enviará automáticamente al veterinario o especialista y la hora quedará libre para otros clientes.</p>
          <div class="cancelar-cita-resumen">
            <strong>{{ citaCancelando.nombreMascota }}</strong>
            <span>{{ citaCancelando.nombreEspecialista }} · {{ formatearFecha(citaCancelando.fechaCita) }}</span>
          </div>
          <textarea
            v-model.trim="motivoCancelacionCliente"
            class="form-control"
            rows="4"
            placeholder="Motivo de la cancelación..."
          ></textarea>
          <div class="modal-cancelacion-actions">
            <button type="button" class="btn btn-outline-secondary" @click="cerrarCancelarCitaCliente">Volver</button>
            <button type="button" class="btn btn-danger" :disabled="enviandoCita" @click="confirmarCancelarCitaCliente">Cancelar y avisar</button>
          </div>
        </div>
      </div>

      <div class="row mt-4">
        <div class="col-md-6 mb-3">
          <RouterLink
            to="/favoritos"
            class="card text-decoration-none h-100"
          >
            <div class="card-body text-center">
              <i
                class="bi bi-heart-fill text-danger"
                style="font-size: 2rem;"
              ></i>
              <h4>Mis favoritos</h4>
              <p class="text-muted">Ver los animales que has marcado</p>
            </div>
          </RouterLink>
        </div>

        <div class="col-md-6 mb-3">
          <RouterLink
            to="/mis-solicitudes"
            class="card text-decoration-none h-100"
          >
            <div class="card-body text-center">
              <i
                class="bi bi-clipboard-heart text-success"
                style="font-size: 2rem;"
              ></i>
              <h4>Mis solicitudes</h4>
              <p class="text-muted">Consulta el estado de tus adopciones</p>
            </div>
          </RouterLink>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.area-page {
  min-height: 100vh;
  background: #f6f8f7;
}

.area-hero {
  background: linear-gradient(135deg, #198754, #20c997);
  color: white;
  border-radius: 26px;
  padding: 32px;
  box-shadow: 0 18px 45px rgba(25, 135, 84, 0.22);
}

.area-hero span,
.section-title span {
  font-weight: 900;
  text-transform: uppercase;
  letter-spacing: 0.04em;
  font-size: 0.82rem;
}

.area-hero h1,
.profile-card h2,
.section-title h2 {
  font-weight: 950;
  margin: 5px 0;
}

.area-hero p,
.section-title p,
.profile-card-header p {
  margin: 0;
  color: inherit;
  opacity: 0.9;
}

.profile-card,
.cita-form-card,
.mis-citas-card {
  background: white;
  border-radius: 24px;
  padding: 24px;
  box-shadow: 0 14px 34px rgba(15, 23, 42, 0.08);
}

.profile-card-header {
  margin-bottom: 18px;
}

.telefono-grid {
  display: grid;
  grid-template-columns: minmax(210px, 0.9fr) 1.1fr;
  gap: 10px;
}

.mensaje-error {
  color: #842029;
  background: #f8d7da;
  border: 1px solid #f5c2c7;
  padding: 12px;
  border-radius: 12px;
  margin: 16px 0;
}

.mensaje-ok {
  color: #0f5132;
  background: #d1e7dd;
  border: 1px solid #badbcc;
  padding: 12px;
  border-radius: 12px;
  margin: 16px 0;
}

.btn-primario {
  background: #198754;
  color: white;
  border: none;
  border-radius: 12px;
  padding: 10px 18px;
  font-weight: 900;
  cursor: pointer;
}

.btn-primario:disabled {
  opacity: 0.65;
  cursor: not-allowed;
}

.citas-layout {
  display: grid;
  grid-template-columns: 1.15fr 0.85fr;
  gap: 24px;
  align-items: start;
}

.section-title {
  margin-bottom: 18px;
}

.section-title span {
  color: #198754;
}

.section-title p {
  color: #667085;
}

.especialista-preview {
  background: #eaf7ef;
  border-left: 5px solid #198754;
  border-radius: 16px;
  padding: 14px;
}

.especialista-preview strong,
.especialista-preview span {
  display: block;
}

.especialista-preview span {
  color: #198754;
  font-weight: 800;
}

.especialista-preview p {
  margin: 6px 0 0;
  color: #344054;
}

.cliente-agenda-card {
  background: #f8faf9;
  border: 1px solid #dcefe3;
  border-radius: 20px;
  padding: 16px;
}

.cliente-agenda-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
  margin-bottom: 12px;
}

.cliente-agenda-head p {
  margin: 0;
  color: #667085;
}

.slot-elegido {
  background: #198754;
  color: white;
  border-radius: 999px;
  padding: 7px 12px;
  font-weight: 900;
  white-space: nowrap;
}

.cliente-agenda-grid {
  display: grid;
  grid-template-columns: repeat(7, minmax(150px, 1fr));
  gap: 10px;
  overflow-x: auto;
  padding-bottom: 6px;
}

.cliente-dia {
  min-width: 150px;
  background: white;
  border: 1px solid #e4e7ec;
  border-radius: 16px;
  padding: 10px;
  display: grid;
  gap: 7px;
}

.cliente-dia > strong {
  color: #198754;
  text-transform: capitalize;
}

.cliente-dia > small {
  color: #667085;
  font-weight: 800;
}

.cliente-slot {
  border: 1px solid #d0d5dd;
  border-radius: 12px;
  padding: 8px;
  text-align: left;
  display: grid;
  background: #f1f5f9;
  color: #667085;
}

.cliente-slot.libre {
  background: #ecfdf3;
  border-color: #86efac;
  color: #14532d;
}

.cliente-slot.selected {
  outline: 3px solid rgba(25, 135, 84, 0.25);
  background: #d1fae5;
}

.cliente-slot.reservada {
  background: #fee2e2;
  border-color: #fecaca;
  color: #991b1b;
}

.cliente-slot.bloqueada {
  background: #fffbeb;
  border-color: #fde68a;
  color: #92400e;
}

.cliente-slot small {
  font-size: 0.72rem;
}

.cita-list {
  display: grid;
  gap: 12px;
}

.cita-client-card {
  border: 1px solid #e4e7ec;
  border-radius: 18px;
  padding: 16px;
  background: #ffffff;
}

.cita-client-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
}

.cita-client-head strong,
.cita-client-head span {
  display: block;
}

.cita-client-head strong {
  color: #111827;
  font-size: 1.05rem;
}

.cita-client-head span {
  color: #198754;
  font-weight: 800;
}

.cita-client-card p {
  color: #667085;
  margin: 10px 0;
}

.cita-client-card small {
  color: #667085;
  font-weight: 800;
}

.empty-citas {
  background: #f8faf9;
  border: 1px dashed #cbd5d1;
  border-radius: 18px;
  padding: 22px;
  text-align: center;
  color: #667085;
}

.badge-pendiente,
.badge-programada,
.badge-completada,
.badge-cancelada,
.badge-default {
  border-radius: 999px;
  padding: 6px 10px;
  font-size: 0.75rem;
  font-style: normal;
  font-weight: 900;
  white-space: nowrap;
}

.badge-pendiente {
  background: #fef3c7;
  color: #92400e;
}

.badge-programada {
  background: #dbeafe;
  color: #1d4ed8;
}

.badge-completada {
  background: #dcfce7;
  color: #166534;
}

.badge-cancelada {
  background: #fee2e2;
  color: #991b1b;
}

.badge-default {
  background: #f1f5f9;
  color: #475569;
}

.cita-cancelada-cliente{background:#fff7f7;border-color:#fecaca}.canceladas-cliente-list{max-height:360px;overflow:auto;padding-right:4px}.modal-cancelacion-cita{position:fixed;inset:0;background:rgba(15,23,42,.48);z-index:2100;display:grid;place-items:center;padding:20px}.modal-cancelacion-cita-card{background:#fff;border-radius:24px;padding:24px;width:min(560px,96vw);box-shadow:0 24px 70px rgba(0,0,0,.28)}.modal-cancelacion-cita-card h2{font-weight:950;color:#dc3545}.modal-cancelacion-cita-card p{color:#667085}.cancelar-cita-resumen{background:#f8faf9;border-radius:16px;padding:12px;margin:12px 0;display:grid}.modal-cancelacion-actions{display:flex;justify-content:flex-end;gap:10px;margin-top:14px;flex-wrap:wrap}

@media (max-width: 992px) {
  .citas-layout {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .telefono-grid {
    grid-template-columns: 1fr;
  }

  .area-hero {
    padding: 24px;
  }
}
.comunidad-alerta{margin-bottom:1rem;border-radius:18px;font-weight:850}.community-avatar-preview{width:86px;height:86px;border-radius:999px;background:#eaf7ef;display:grid;place-items:center;overflow:hidden;color:#198754;font-size:2rem;font-weight:900}.community-avatar-preview img{width:100%;height:100%;object-fit:cover}.comunidad-profile-card textarea{resize:vertical}.avatar-choice-grid{display:grid;grid-template-columns:repeat(2,minmax(0,1fr));gap:1rem}.avatar-choice-card{border:1px solid #dcefe3;border-radius:18px;padding:1rem;background:#fbfffd}.avatar-choice-card small{display:block;color:#6c757d;margin-top:.45rem}.emoji-avatar-grid{display:flex;flex-wrap:wrap;gap:.45rem}.emoji-avatar-btn{width:42px;height:42px;border-radius:999px;border:1px solid #cfe8d7;background:#fff;font-size:1.35rem;display:grid;place-items:center;transition:.15s}.emoji-avatar-btn:hover,.emoji-avatar-btn.active{background:#dff5e7;border-color:#198754;transform:translateY(-1px)}@media (max-width: 768px){.avatar-choice-grid{grid-template-columns:1fr}}

.cliente-week-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 10px;
  background: white;
  border: 1px solid #e4e7ec;
  border-radius: 16px;
  padding: 10px 12px;
  margin-bottom: 12px;
}

.cliente-week-toolbar strong {
  color: #198754;
  font-weight: 950;
  text-align: center;
}

.cliente-agenda-card {
  background: linear-gradient(180deg, #f8faf9, #ffffff);
  border: 1px solid #dcefe3;
  border-radius: 22px;
  padding: 18px;
  box-shadow: 0 12px 28px rgba(15, 23, 42, .06);
}

.cliente-agenda-grid {
  display: grid;
  grid-template-columns: repeat(7, minmax(135px, 1fr));
  gap: 10px;
  overflow-x: auto;
  padding: 4px 2px 8px;
}

.cliente-dia {
  min-width: 135px;
  background: white;
  border: 1px solid #e4e7ec;
  border-radius: 18px;
  padding: 11px;
  display: grid;
  gap: 8px;
  box-shadow: 0 8px 18px rgba(15, 23, 42, .04);
}

.cliente-slot.reservada,
.cliente-slot.bloqueada {
  cursor: not-allowed;
}

@media (max-width: 768px) {
  .cliente-week-toolbar {
    flex-direction: column;
    align-items: stretch;
  }

  .cliente-agenda-grid {
    grid-template-columns: repeat(7, minmax(126px, 1fr));
  }
}

.drop-zone{border:2px dashed #bde5ca;background:#f8faf9;border-radius:18px;padding:14px;display:grid;place-items:center;text-align:center;color:#198754;font-weight:900;cursor:pointer;transition:.2s}.drop-zone input{display:none}.drop-zone:hover{background:#eaf7ef;border-color:#198754}.image-drop-zone{min-height:58px}
</style>
