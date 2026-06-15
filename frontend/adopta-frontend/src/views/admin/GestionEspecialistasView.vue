<script setup>
import { computed, onMounted, ref } from 'vue'
import { especialistaService } from '@/services/especialistaService'

const especialistas = ref([])
const cargando = ref(false)
const guardando = ref(false)
const borrando = ref(null)
const error = ref('')
const mensaje = ref('')
const modalAbierto = ref(false)
const editando = ref(false)
const idEditando = ref(null)
const busqueda = ref('')
const filtroTipo = ref('TODOS')
const filtroEstado = ref('TODOS')
const imagenArchivo = ref(null)
const previewImagen = ref('')

const form = ref({
  nombre: '',
  especialidad: '',
  tipo: 'VETERINARIO',
  email: '',
  telefono: '',
  descripcion: '',
  imagen: '',
  resumen: '',
  historia: '',
  experiencia: '',
  formacion: '',
  horario: '',
  servicios: '',
  activo: true,
  visible: true,
  orden: 0
})

const normalizar = (e) => ({
  idEspecialista: e.idEspecialista || e.id_especialista || e.id,
  nombre: e.nombre || '',
  especialidad: e.especialidad || '',
  tipo: e.tipo || 'ESPECIALISTA',
  email: e.email || '',
  telefono: e.telefono || '',
  descripcion: e.descripcion || '',
  imagen: e.imagen || '',
  resumen: e.resumen || '',
  historia: e.historia || '',
  experiencia: e.experiencia || '',
  formacion: e.formacion || '',
  horario: e.horario || '',
  servicios: e.servicios || '',
  activo: e.activo !== false && e.activo !== 0,
  visible: e.visible !== false && e.visible !== 0,
  orden: Number(e.orden || 0)
})

const obtenerMensajeError = (e, fallback = 'Ha ocurrido un error') => {
  return e?.response?.data?.mensaje || e?.mensajeSeguro || e?.message || fallback
}

const cargar = async () => {
  try {
    cargando.value = true
    error.value = ''

    const resp = await especialistaService.listarAdmin()
    especialistas.value = Array.isArray(resp.data)
      ? resp.data.map(normalizar)
      : []
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudieron cargar los especialistas.')
  } finally {
    cargando.value = false
  }
}

onMounted(cargar)

const especialistasFiltrados = computed(() => {
  const q = busqueda.value.trim().toLowerCase()

  return especialistas.value.filter((e) => {
    const coincideTexto =
      !q ||
      e.nombre.toLowerCase().includes(q) ||
      e.especialidad.toLowerCase().includes(q) ||
      e.email.toLowerCase().includes(q) ||
      e.telefono.toLowerCase().includes(q) ||
      e.resumen.toLowerCase().includes(q) ||
      e.servicios.toLowerCase().includes(q)

    const coincideTipo = filtroTipo.value === 'TODOS' || e.tipo === filtroTipo.value

    const coincideEstado =
      filtroEstado.value === 'TODOS' ||
      (filtroEstado.value === 'PUBLICOS' && e.activo && e.visible) ||
      (filtroEstado.value === 'OCULTOS' && !e.visible) ||
      (filtroEstado.value === 'INACTIVOS' && !e.activo)

    return coincideTexto && coincideTipo && coincideEstado
  })
})

const totalPublicos = computed(() => especialistas.value.filter((e) => e.activo && e.visible).length)
const totalVeterinarios = computed(() => especialistas.value.filter((e) => e.tipo === 'VETERINARIO').length)
const totalEspecialistas = computed(() => especialistas.value.filter((e) => e.tipo === 'ESPECIALISTA').length)
const totalOcultos = computed(() => especialistas.value.filter((e) => !e.visible || !e.activo).length)

const limpiarForm = () => {
  form.value = {
    nombre: '',
    especialidad: '',
    tipo: 'VETERINARIO',
    email: '',
    telefono: '',
    descripcion: '',
    imagen: '',
    resumen: '',
    historia: '',
    experiencia: '',
    formacion: '',
    horario: '',
    servicios: '',
    activo: true,
    visible: true,
    orden: especialistas.value.length + 1
  }
  imagenArchivo.value = null
  previewImagen.value = ''
}

const abrirCrear = () => {
  error.value = ''
  mensaje.value = ''
  editando.value = false
  idEditando.value = null
  limpiarForm()
  modalAbierto.value = true
}

const abrirEditar = (especialista) => {
  error.value = ''
  mensaje.value = ''
  editando.value = true
  idEditando.value = especialista.idEspecialista
  imagenArchivo.value = null
  previewImagen.value = especialista.imagen || ''

  form.value = {
    nombre: especialista.nombre,
    especialidad: especialista.especialidad,
    tipo: especialista.tipo,
    email: especialista.email,
    telefono: especialista.telefono,
    descripcion: especialista.descripcion,
    imagen: especialista.imagen,
    resumen: especialista.resumen,
    historia: especialista.historia,
    experiencia: especialista.experiencia,
    formacion: especialista.formacion,
    horario: especialista.horario,
    servicios: especialista.servicios,
    activo: especialista.activo,
    visible: especialista.visible,
    orden: especialista.orden
  }

  modalAbierto.value = true
}

const cerrarModal = () => {
  modalAbierto.value = false
  editando.value = false
  idEditando.value = null
  imagenArchivo.value = null
  previewImagen.value = ''
}

const seleccionarImagen = (event) => {
  const archivo = event.target.files?.[0] || null
  imagenArchivo.value = archivo

  if (!archivo) {
    previewImagen.value = form.value.imagen || ''
    return
  }

  if (!archivo.type.startsWith('image/')) {
    alert('Selecciona una imagen válida.')
    imagenArchivo.value = null
    event.target.value = ''
    return
  }

  if (archivo.size > 5 * 1024 * 1024) {
    alert('La imagen no puede superar los 5MB.')
    imagenArchivo.value = null
    event.target.value = ''
    return
  }

  previewImagen.value = URL.createObjectURL(archivo)
}

const validar = () => {
  if (!form.value.nombre.trim()) return 'El nombre es obligatorio.'
  if (!form.value.especialidad.trim()) return 'La especialidad es obligatoria.'
  if (!form.value.resumen.trim()) return 'El resumen público es obligatorio.'
  if (!form.value.historia.trim()) return 'La historia del especialista es obligatoria.'
  return null
}

const guardar = async () => {
  error.value = ''
  mensaje.value = ''

  const err = validar()
  if (err) {
    error.value = err
    alert(err)
    return
  }

  try {
    guardando.value = true
    let imagenFinal = form.value.imagen.trim()

    if (imagenArchivo.value) {
      const respImagen = await especialistaService.subirImagen(imagenArchivo.value)
      imagenFinal = respImagen.data?.url || imagenFinal
    }

    const payload = {
      ...form.value,
      imagen: imagenFinal,
      nombre: form.value.nombre.trim(),
      especialidad: form.value.especialidad.trim(),
      email: form.value.email.trim(),
      telefono: form.value.telefono.trim(),
      descripcion: form.value.descripcion.trim(),
      resumen: form.value.resumen.trim(),
      historia: form.value.historia.trim(),
      experiencia: form.value.experiencia.trim(),
      formacion: form.value.formacion.trim(),
      horario: form.value.horario.trim(),
      servicios: form.value.servicios.trim(),
      orden: Number(form.value.orden || 0),
      activo: Boolean(form.value.activo),
      visible: Boolean(form.value.visible)
    }

    if (editando.value && idEditando.value) {
      await especialistaService.actualizar(idEditando.value, payload)
      mensaje.value = 'Especialista actualizado correctamente.'
    } else {
      await especialistaService.crear(payload)
      mensaje.value = 'Especialista creado correctamente.'
    }

    alert(mensaje.value)
    cerrarModal()
    await cargar()
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo guardar el especialista.')
    alert(error.value)
  } finally {
    guardando.value = false
  }
}

const toggleVisible = async (especialista) => {
  try {
    await especialistaService.cambiarVisible(especialista.idEspecialista, !especialista.visible)
    await cargar()
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo cambiar la visibilidad.')
    alert(error.value)
  }
}

const toggleActivo = async (especialista) => {
  try {
    await especialistaService.cambiarActivo(especialista.idEspecialista, !especialista.activo)
    await cargar()
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo cambiar el estado.')
    alert(error.value)
  }
}

const borrar = async (especialista) => {
  if (!confirm(`¿Seguro que quieres eliminar o desactivar a ${especialista.nombre}?`)) return

  try {
    borrando.value = especialista.idEspecialista
    await especialistaService.borrar(especialista.idEspecialista)
    await cargar()
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo eliminar el especialista.')
    alert(error.value)
  } finally {
    borrando.value = null
  }
}

const lineas = (texto) => String(texto || '')
  .split(/\n+/)
  .map((l) => l.trim())
  .filter(Boolean)

const imagen = (e) => e.imagen || 'https://images.unsplash.com/photo-1559839734-2b71ea197ec2?auto=format&fit=crop&w=900&q=80'
</script>

<template>
  <div class="gestion-especialistas-page">
    <div class="container py-4">
      <section class="admin-hero mb-4">
        <div>
          <span>Panel veterinario</span>
          <h1>Gestión de especialistas</h1>
          <p>
            Administra el equipo profesional que aparecerá en la web pública y que los clientes podrán escoger al solicitar citas.
          </p>
        </div>

        <button type="button" class="btn btn-light btn-lg fw-bold" @click="abrirCrear">
          Nuevo especialista
        </button>
      </section>

      <div v-if="error" class="alert alert-danger shadow-sm">{{ error }}</div>
      <div v-if="mensaje" class="alert alert-success shadow-sm">{{ mensaje }}</div>

      <div class="row g-3 mb-4">
        <div class="col-md-3">
          <div class="stat-card"><span>Total</span><strong>{{ especialistas.length }}</strong></div>
        </div>
        <div class="col-md-3">
          <div class="stat-card"><span>Públicos</span><strong>{{ totalPublicos }}</strong></div>
        </div>
        <div class="col-md-3">
          <div class="stat-card"><span>Veterinarios</span><strong>{{ totalVeterinarios }}</strong></div>
        </div>
        <div class="col-md-3">
          <div class="stat-card"><span>Especialistas</span><strong>{{ totalEspecialistas }}</strong></div>
        </div>
      </div>

      <section class="toolbar-admin mb-4">
        <input v-model="busqueda" type="text" class="form-control" placeholder="Buscar por nombre, especialidad, email, teléfono o servicio..." />

        <select v-model="filtroTipo" class="form-select">
          <option value="TODOS">Todos los tipos</option>
          <option value="VETERINARIO">Veterinarios</option>
          <option value="ESPECIALISTA">Especialistas</option>
        </select>

        <select v-model="filtroEstado" class="form-select">
          <option value="TODOS">Todos los estados</option>
          <option value="PUBLICOS">Públicos</option>
          <option value="OCULTOS">Ocultos</option>
          <option value="INACTIVOS">Inactivos</option>
        </select>

        <button type="button" class="btn btn-outline-success" @click="cargar">
          Actualizar
        </button>
      </section>

      <div v-if="cargando" class="alert alert-info">Cargando especialistas...</div>

      <div v-else-if="especialistasFiltrados.length === 0" class="empty-card">
        No hay especialistas que coincidan con los filtros.
      </div>

      <div v-else class="row g-4">
        <div v-for="e in especialistasFiltrados" :key="e.idEspecialista" class="col-lg-6">
          <article class="specialist-admin-card">
            <div class="admin-img">
              <img :src="imagen(e)" :alt="e.nombre" />
            </div>

            <div class="admin-body">
              <div class="badges">
                <span class="badge" :class="e.tipo === 'VETERINARIO' ? 'bg-success' : 'bg-primary'">
                  {{ e.tipo === 'VETERINARIO' ? 'Veterinario' : 'Especialista' }}
                </span>

                <span class="badge" :class="e.visible ? 'bg-info text-dark' : 'bg-secondary'">
                  {{ e.visible ? 'Visible' : 'Oculto' }}
                </span>

                <span class="badge" :class="e.activo ? 'bg-success' : 'bg-danger'">
                  {{ e.activo ? 'Activo' : 'Inactivo' }}
                </span>
              </div>

              <h2>{{ e.nombre }}</h2>
              <strong>{{ e.especialidad }}</strong>
              <p>{{ e.resumen || e.descripcion }}</p>

              <div class="meta-list">
                <span v-if="e.email"><i class="bi bi-envelope"></i> {{ e.email }}</span>
                <span v-if="e.telefono"><i class="bi bi-telephone"></i> {{ e.telefono }}</span>
                <span v-if="e.horario"><i class="bi bi-clock"></i> {{ e.horario }}</span>
              </div>

              <div v-if="lineas(e.servicios).length" class="services-mini">
                <span v-for="servicio in lineas(e.servicios).slice(0, 4)" :key="servicio">
                  {{ servicio }}
                </span>
              </div>

              <div class="actions">
                <button class="btn btn-sm btn-outline-primary" @click="abrirEditar(e)">Editar</button>
                <button class="btn btn-sm btn-outline-success" @click="toggleVisible(e)">
                  {{ e.visible ? 'Ocultar web' : 'Mostrar web' }}
                </button>
                <button class="btn btn-sm btn-outline-warning" @click="toggleActivo(e)">
                  {{ e.activo ? 'Desactivar' : 'Activar' }}
                </button>
                <button class="btn btn-sm btn-outline-danger" :disabled="borrando === e.idEspecialista" @click="borrar(e)">
                  {{ borrando === e.idEspecialista ? 'Eliminando...' : 'Eliminar' }}
                </button>
              </div>
            </div>
          </article>
        </div>
      </div>

      <div v-if="modalAbierto" class="modal-layer" @click.self="cerrarModal">
        <div class="modal-card">
          <div class="modal-head">
            <div>
              <h2>{{ editando ? 'Editar especialista' : 'Nuevo especialista' }}</h2>
              <p>Completa la información pública y los datos internos para citas.</p>
            </div>
            <button type="button" class="btn-close" @click="cerrarModal"></button>
          </div>

          <form @submit.prevent="guardar">
            <div class="row g-3">
              <div class="col-md-6">
                <label class="form-label">Nombre *</label>
                <input v-model.trim="form.nombre" class="form-control" required />
              </div>

              <div class="col-md-4">
                <label class="form-label">Especialidad *</label>
                <input v-model.trim="form.especialidad" class="form-control" required />
              </div>

              <div class="col-md-2">
                <label class="form-label">Orden</label>
                <input v-model.number="form.orden" type="number" class="form-control" min="0" />
              </div>

              <div class="col-md-4">
                <label class="form-label">Tipo</label>
                <select v-model="form.tipo" class="form-select">
                  <option value="VETERINARIO">Veterinario</option>
                  <option value="ESPECIALISTA">Especialista</option>
                </select>
              </div>

              <div class="col-md-4">
                <label class="form-label">Email</label>
                <input v-model.trim="form.email" type="email" class="form-control" />
              </div>

              <div class="col-md-4">
                <label class="form-label">Teléfono</label>
                <input v-model.trim="form.telefono" class="form-control" />
              </div>

              <div class="col-12">
                <label class="form-label">Imagen</label>
                <div class="image-editor">
                  <div class="row g-3">
                    <div class="col-md-6">
                      <input v-model.trim="form.imagen" type="url" class="form-control" placeholder="URL de imagen" />
                      <small class="text-muted">Puedes pegar una URL externa.</small>
                    </div>
                    <div class="col-md-6">
                      <input type="file" class="form-control" accept="image/png,image/jpeg,image/jpg,image/webp" @change="seleccionarImagen" />
                      <small class="text-muted">O subir una imagen desde el PC. Máximo 5MB.</small>
                    </div>
                  </div>

                  <div v-if="previewImagen || form.imagen" class="preview-box mt-3">
                    <img :src="previewImagen || form.imagen" alt="Vista previa" />
                    <div>
                      <strong>Vista previa</strong>
                      <p class="mb-2">Esta imagen aparecerá en la web pública.</p>
                      <button type="button" class="btn btn-sm btn-outline-danger" @click="form.imagen = ''; previewImagen = ''; imagenArchivo = null">
                        Quitar imagen
                      </button>
                    </div>
                  </div>
                </div>
              </div>

              <div class="col-12">
                <label class="form-label">Resumen público *</label>
                <textarea v-model.trim="form.resumen" class="form-control" rows="3" maxlength="500" required></textarea>
              </div>

              <div class="col-12">
                <label class="form-label">Descripción corta para citas</label>
                <textarea v-model.trim="form.descripcion" class="form-control" rows="3"></textarea>
              </div>

              <div class="col-12">
                <label class="form-label">Historia del especialista *</label>
                <textarea v-model.trim="form.historia" class="form-control" rows="6" required></textarea>
              </div>

              <div class="col-md-6">
                <label class="form-label">Experiencia</label>
                <input v-model.trim="form.experiencia" class="form-control" placeholder="Más de 8 años de experiencia" />
              </div>

              <div class="col-md-6">
                <label class="form-label">Horario</label>
                <input v-model.trim="form.horario" class="form-control" placeholder="Lunes a viernes · Mañanas y tardes" />
              </div>

              <div class="col-12">
                <label class="form-label">Formación</label>
                <textarea v-model.trim="form.formacion" class="form-control" rows="3"></textarea>
              </div>

              <div class="col-12">
                <label class="form-label">Servicios</label>
                <textarea v-model.trim="form.servicios" class="form-control" rows="4" placeholder="Un servicio por línea"></textarea>
                <small class="text-muted">Escribe un servicio por línea para que aparezcan como etiquetas.</small>
              </div>

              <div class="col-12">
                <div class="form-check form-switch">
                  <input v-model="form.visible" class="form-check-input" type="checkbox" id="visible" />
                  <label class="form-check-label" for="visible">Mostrar en web pública</label>
                </div>

                <div class="form-check form-switch mt-2">
                  <input v-model="form.activo" class="form-check-input" type="checkbox" id="activo" />
                  <label class="form-check-label" for="activo">Disponible para citas</label>
                </div>
              </div>
            </div>

            <div class="modal-actions">
              <button type="button" class="btn btn-outline-secondary" @click="cerrarModal">Cancelar</button>
              <button type="submit" class="btn btn-success" :disabled="guardando">
                {{ guardando ? 'Guardando...' : 'Guardar especialista' }}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.gestion-especialistas-page {
  min-height: 100vh;
  background: #f6f8f7;
}

.admin-hero {
  background: linear-gradient(135deg, #198754, #20c997);
  color: white;
  border-radius: 28px;
  padding: 34px;
  display: flex;
  justify-content: space-between;
  gap: 24px;
  align-items: center;
  box-shadow: 0 18px 45px rgba(25, 135, 84, 0.22);
}

.admin-hero span {
  font-weight: 900;
  opacity: 0.9;
}

.admin-hero h1 {
  font-weight: 950;
  margin: 6px 0;
}

.admin-hero p {
  margin: 0;
  max-width: 720px;
  opacity: 0.95;
}

.stat-card,
.toolbar-admin,
.empty-card,
.specialist-admin-card {
  background: white;
  border-radius: 22px;
  box-shadow: 0 12px 30px rgba(15, 23, 42, 0.07);
}

.stat-card {
  padding: 22px;
}

.stat-card span {
  display: block;
  color: #667085;
  font-weight: 800;
}

.stat-card strong {
  color: #198754;
  font-weight: 950;
  font-size: 2rem;
}

.toolbar-admin {
  padding: 18px;
  display: grid;
  grid-template-columns: 1fr 190px 190px auto;
  gap: 12px;
}

.empty-card {
  padding: 32px;
  color: #667085;
  text-align: center;
}

.specialist-admin-card {
  overflow: hidden;
  display: grid;
  grid-template-columns: 190px 1fr;
  height: 100%;
}

.admin-img {
  background: #eaf7ef;
  min-height: 260px;
}

.admin-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.admin-body {
  padding: 22px;
}

.badges,
.actions,
.services-mini,
.meta-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.admin-body h2 {
  font-weight: 950;
  color: #111827;
  margin: 10px 0 2px;
}

.admin-body strong {
  display: block;
  color: #198754;
  margin-bottom: 8px;
}

.admin-body p {
  color: #667085;
}

.meta-list {
  color: #667085;
  font-size: 0.88rem;
  margin-bottom: 12px;
}

.services-mini span {
  background: #eaf7ef;
  color: #198754;
  border-radius: 999px;
  padding: 6px 10px;
  font-size: 0.78rem;
  font-weight: 900;
}

.actions {
  margin-top: 16px;
}

.modal-layer {
  position: fixed;
  inset: 0;
  background: rgba(15, 23, 42, 0.58);
  z-index: 2000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
}

.modal-card {
  width: min(980px, 100%);
  max-height: 92vh;
  overflow-y: auto;
  background: white;
  border-radius: 26px;
  padding: 26px;
  box-shadow: 0 24px 70px rgba(15, 23, 42, 0.32);
}

.modal-head {
  display: flex;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 20px;
}

.modal-head h2 {
  color: #198754;
  font-weight: 950;
}

.modal-head p {
  color: #667085;
  margin: 0;
}

.modal-actions {
  display: flex;
  justify-content: end;
  gap: 10px;
  margin-top: 24px;
}

.image-editor {
  background: #f8faf9;
  border: 1px solid #e4e7ec;
  border-radius: 18px;
  padding: 18px;
}

.preview-box {
  display: flex;
  gap: 16px;
  align-items: center;
  background: white;
  border: 1px solid #e4e7ec;
  border-radius: 16px;
  padding: 14px;
}

.preview-box img {
  width: 180px;
  height: 110px;
  object-fit: cover;
  border-radius: 12px;
}

@media (max-width: 992px) {
  .admin-hero,
  .modal-head {
    flex-direction: column;
    align-items: flex-start;
  }

  .toolbar-admin {
    grid-template-columns: 1fr;
  }

  .specialist-admin-card {
    grid-template-columns: 1fr;
  }

  .admin-img {
    height: 240px;
  }

  .preview-box {
    flex-direction: column;
    align-items: flex-start;
  }

  .preview-box img {
    width: 100%;
    height: 190px;
  }
}
</style>
