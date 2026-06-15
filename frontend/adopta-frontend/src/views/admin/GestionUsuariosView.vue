<script setup>
import { computed, onMounted, ref } from 'vue'
import { usuarioService } from '@/services/usuarioService'
import { validarContenidoVisible } from '@/utils/contentSecurity'

const usuarios = ref([])
const cargando = ref(false)
const guardando = ref(false)
const eliminando = ref(null)
const busqueda = ref('')
const filtroRol = ref('TODOS')
const mensaje = ref('')
const error = ref('')
const detalle = ref(null)
const modalDetalle = ref(false)
const modalForm = ref(false)
const modoEdicion = ref(false)
const modalError = ref('')

const form = ref({
  idUsuario: null,
  nombre: '',
  email: '',
  password: '',
  telefono: '',
  direccion: '',
  tipo: 'VETERINARIO',
  especialidad: '',
  descripcion: ''
})

const obtenerMensajeError = (e, fallback) => e?.response?.data?.mensaje || e?.response?.data?.error || e?.response?.data?.message || e?.message || fallback

const rolesArray = (rolesRaw) => {
  if (Array.isArray(rolesRaw)) return rolesRaw.map((r) => typeof r === 'string' ? r : (r.authority || r.nombre || r.rol || '')).filter(Boolean)
  if (typeof rolesRaw === 'string') return rolesRaw.split(',').map((r) => r.trim()).filter(Boolean)
  return []
}

const normalizarUsuario = (u) => {
  const roles = rolesArray(u.roles || u.rol || u.nombreRol || u.authorities)
  return {
    idUsuario: u.idUsuario || u.id_usuario || u.id || null,
    nombre: u.nombre || u.name || 'Sin nombre',
    email: u.email || u.correo || 'Sin email',
    telefono: u.telefono || u.phone || '',
    direccion: u.direccion || '',
    fechaRegistro: u.fechaRegistro || u.fechaAlta || u.fechaCreacion || null,
    activo: u.activo !== false,
    fotoPerfil: u.fotoPerfil || u.foto_perfil || '',
    nombrePublico: u.nombrePublico || u.nombre_publico || '',
    biografia: u.biografia || '',
    idEspecialista: u.idEspecialista || u.id_especialista || null,
    tipoEspecialista: u.tipoEspecialista || u.tipo || '',
    especialidad: u.especialidad || '',
    descripcionEspecialista: u.descripcionEspecialista || u.descripcion || '',
    roles
  }
}

const esEspecialista = (u) => u?.roles?.some((r) => String(r).toUpperCase().includes('ESPECIALISTA')) || !!u?.idEspecialista
const esAdmin = (u) => u?.roles?.some((r) => String(r).toUpperCase().includes('ADMIN'))
const esCliente = (u) => u?.roles?.some((r) => String(r).toUpperCase().includes('CLIENTE'))

const cargarUsuarios = async () => {
  cargando.value = true
  mensaje.value = ''
  error.value = ''
  try {
    const resp = await usuarioService.listar()
    usuarios.value = Array.isArray(resp.data) ? resp.data.map(normalizarUsuario) : []
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudieron cargar los usuarios.')
    usuarios.value = []
  } finally {
    cargando.value = false
  }
}

onMounted(cargarUsuarios)

const usuariosFiltrados = computed(() => {
  const q = busqueda.value.toLowerCase().trim()
  return usuarios.value.filter((u) => {
    if (filtroRol.value === 'ESPECIALISTAS' && !esEspecialista(u)) return false
    if (filtroRol.value === 'CLIENTES' && !esCliente(u)) return false
    if (filtroRol.value === 'ADMIN' && !esAdmin(u)) return false
    if (!q) return true
    return [u.idUsuario, u.nombre, u.email, u.telefono, u.direccion, u.especialidad, u.tipoEspecialista, u.roles.join(' ')].join(' ').toLowerCase().includes(q)
  })
})

const totalAdmins = computed(() => usuarios.value.filter(esAdmin).length)
const totalClientes = computed(() => usuarios.value.filter(esCliente).length)
const totalEspecialistas = computed(() => usuarios.value.filter(esEspecialista).length)
const totalActivos = computed(() => usuarios.value.filter((u) => u.activo).length)

const formatearFecha = (fecha) => {
  if (!fecha) return 'Sin fecha'
  try { return new Date(fecha).toLocaleString('es-ES') } catch { return 'Sin fecha' }
}

const rolPrincipal = (usuario) => {
  if (esAdmin(usuario)) return 'ADMIN'
  if (esEspecialista(usuario)) return 'ESPECIALISTA'
  if (esCliente(usuario)) return 'CLIENTE'
  return usuario.roles?.[0]?.replace('ROLE_', '') || 'SIN_ROL'
}

const claseRol = (usuario) => {
  const rol = rolPrincipal(usuario).toUpperCase()
  if (rol.includes('ADMIN')) return 'rol-admin'
  if (rol.includes('ESPECIALISTA')) return 'rol-especialista'
  if (rol.includes('CLIENTE')) return 'rol-cliente'
  return 'rol-default'
}

const limpiarBusqueda = () => { busqueda.value = '' }

const urlPerfil = (url = '') => {
  const u = String(url || '')
  if (!u) return ''
  if (/^[\p{Emoji_Presentation}\p{Extended_Pictographic}]/u.test(u)) return ''
  if (u.startsWith('http')) return u
  if (u.startsWith('/uploads')) return `http://localhost:8080${u}`
  return u
}
const avatarFallback = (u) => u.fotoPerfil && !urlPerfil(u.fotoPerfil) ? u.fotoPerfil : String(u.nombre || '?').charAt(0).toUpperCase()

const abrirDetalle = async (usuario) => {
  try {
    const resp = await usuarioService.detalle(usuario.idUsuario)
    detalle.value = normalizarUsuario(resp.data || usuario)
  } catch {
    detalle.value = usuario
  }
  modalDetalle.value = true
}

const cerrarDetalle = () => {
  modalDetalle.value = false
  detalle.value = null
}

const resetForm = () => {
  form.value = { idUsuario: null, nombre: '', email: '', password: '', telefono: '', direccion: '', tipo: 'VETERINARIO', especialidad: '', descripcion: '' }
}

const abrirCrearEspecialista = () => {
  resetForm()
  modalError.value = ''
  modoEdicion.value = false
  modalForm.value = true
}

const abrirEditarEspecialista = async (usuario) => {
  modalError.value = ''
  if (!esEspecialista(usuario)) {
    error.value = 'Solo puedes editar especialistas desde esta opción.'
    return
  }
  let u = usuario
  try {
    const resp = await usuarioService.detalle(usuario.idUsuario)
    u = normalizarUsuario(resp.data || usuario)
  } catch {}
  form.value = {
    idUsuario: u.idUsuario,
    nombre: u.nombre || '',
    email: u.email || '',
    password: '',
    telefono: u.telefono || '',
    direccion: u.direccion || '',
    tipo: String(u.tipoEspecialista || 'VETERINARIO').toUpperCase() === 'ESPECIALISTA' ? 'ESPECIALISTA' : 'VETERINARIO',
    especialidad: u.especialidad || '',
    descripcion: u.descripcionEspecialista || ''
  }
  modoEdicion.value = true
  modalForm.value = true
}

const guardarEspecialista = async () => {
  guardando.value = true
  mensaje.value = ''
  error.value = ''
  modalError.value = ''
  try {
    const data = { ...form.value }
    const errorContenido = validarContenidoVisible(data)
    if (errorContenido) {
      modalError.value = errorContenido
      return
    }
    if (modoEdicion.value) await usuarioService.editarEspecialista(form.value.idUsuario, data)
    else await usuarioService.crearEspecialista(data)
    mensaje.value = modoEdicion.value ? 'Especialista actualizado correctamente.' : 'Especialista creado correctamente. Ya aparecerá en privados profesionales.'
    modalForm.value = false
    await cargarUsuarios()
  } catch (e) {
    modalError.value = obtenerMensajeError(e, 'No se pudo guardar el especialista.')
  } finally {
    guardando.value = false
  }
}

const borrarUsuario = async (usuario) => {
  const id = usuario.idUsuario
  if (!id) return alert('No se pudo identificar el usuario.')
  const ok = confirm(`¿Eliminar al usuario "${usuario.nombre}"?\n\nEmail: ${usuario.email}\n\nEsta acción no se puede deshacer.`)
  if (!ok) return
  try {
    eliminando.value = id
    mensaje.value = ''
    error.value = ''
    await usuarioService.eliminar(id)
    mensaje.value = `Usuario ${usuario.email} eliminado correctamente.`
    await cargarUsuarios()
  } catch (e) {
    error.value = obtenerMensajeError(e, 'No se pudo eliminar el usuario. Puede tener solicitudes, pedidos o donaciones asociadas.')
  } finally {
    eliminando.value = null
  }
}
</script>

<template>
  <div class="usuarios-admin">
    <div class="page-header">
      <div>
        <h1>Gestión de usuarios</h1>
        <p>Revisa clientes y especialistas. Desde aquí solo se crean y editan especialistas/veterinarios para mantener el flujo profesional.</p>
      </div>
      <div class="header-actions">
        <button type="button" class="btn-outline" @click="cargarUsuarios">Actualizar</button>
        <button type="button" class="btn-primary" @click="abrirCrearEspecialista"><i class="bi bi-plus-circle"></i> Crear especialista</button>
      </div>
    </div>

    <div v-if="mensaje" class="alert-ok">{{ mensaje }}</div>
    <div v-if="error" class="alert-error">{{ error }}</div>

    <div class="stats-grid">
      <div class="stat-card"><span>Total usuarios</span><strong>{{ usuarios.length }}</strong></div>
      <div class="stat-card"><span>Administradores</span><strong>{{ totalAdmins }}</strong></div>
      <div class="stat-card"><span>Clientes</span><strong>{{ totalClientes }}</strong></div>
      <div class="stat-card"><span>Especialistas</span><strong>{{ totalEspecialistas }}</strong></div>
      <div class="stat-card"><span>Activos</span><strong>{{ totalActivos }}</strong></div>
    </div>

    <div class="toolbar">
      <div class="search-box">
        <i class="bi bi-search"></i>
        <input v-model="busqueda" type="text" placeholder="Buscar por nombre, email, teléfono, especialidad o rol..." />
        <button v-if="busqueda" type="button" @click="limpiarBusqueda">Limpiar</button>
      </div>
      <select v-model="filtroRol" class="role-filter">
        <option value="TODOS">Todos</option>
        <option value="ESPECIALISTAS">Especialistas y veterinarios</option>
        <option value="CLIENTES">Clientes</option>
        <option value="ADMIN">Administradores</option>
      </select>
    </div>

    <div v-if="cargando" class="loading"><div class="spinner-border text-success"></div><p>Cargando usuarios...</p></div>
    <div v-else-if="usuariosFiltrados.length === 0" class="empty">No hay usuarios que coincidan con la búsqueda.</div>

    <div v-else class="users-grid">
      <div v-for="usuario in usuariosFiltrados" :key="usuario.idUsuario" class="user-card">
        <div class="user-top">
          <div class="avatar">
            <img v-if="urlPerfil(usuario.fotoPerfil)" :src="urlPerfil(usuario.fotoPerfil)" alt="Foto perfil" />
            <span v-else>{{ avatarFallback(usuario) }}</span>
          </div>
          <div class="user-main">
            <h3>{{ usuario.nombre }}</h3>
            <p>{{ usuario.email }}</p>
            <small v-if="esEspecialista(usuario)">{{ usuario.tipoEspecialista || 'ESPECIALISTA' }} · {{ usuario.especialidad || 'Sin especialidad' }}</small>
          </div>
          <span class="rol-badge" :class="claseRol(usuario)">{{ rolPrincipal(usuario) }}</span>
        </div>

        <div class="user-info">
          <div><span>ID</span><strong>#{{ usuario.idUsuario || '—' }}</strong></div>
          <div><span>Teléfono</span><strong>{{ usuario.telefono || 'No indicado' }}</strong></div>
          <div><span>Dirección</span><strong>{{ usuario.direccion || 'No indicada' }}</strong></div>
          <div><span>Registro</span><strong>{{ formatearFecha(usuario.fechaRegistro) }}</strong></div>
        </div>

        <div class="roles-list">
          <span v-for="rol in usuario.roles" :key="rol">{{ rol }}</span>
          <span v-if="usuario.roles.length === 0">Sin roles</span>
        </div>

        <div class="user-actions">
          <button type="button" class="btn-light" @click="abrirDetalle(usuario)"><i class="bi bi-eye"></i> Ver detalle</button>
          <button v-if="esEspecialista(usuario)" type="button" class="btn-edit" @click="abrirEditarEspecialista(usuario)"><i class="bi bi-pencil-square"></i> Editar especialista</button>
          <button type="button" class="btn-danger" :disabled="eliminando === usuario.idUsuario" @click="borrarUsuario(usuario)">{{ eliminando === usuario.idUsuario ? 'Eliminando...' : 'Eliminar' }}</button>
        </div>
      </div>
    </div>

    <div v-if="modalDetalle && detalle" class="modal-layer" @click.self="cerrarDetalle">
      <section class="modal-card detail-modal">
        <button class="modal-close" type="button" @click="cerrarDetalle">×</button>
        <div class="detail-head">
          <div class="avatar big">
            <img v-if="urlPerfil(detalle.fotoPerfil)" :src="urlPerfil(detalle.fotoPerfil)" alt="Foto perfil" />
            <span v-else>{{ avatarFallback(detalle) }}</span>
          </div>
          <div>
            <h2>{{ detalle.nombre }}</h2>
            <p>{{ detalle.email }}</p>
            <span class="rol-badge" :class="claseRol(detalle)">{{ rolPrincipal(detalle) }}</span>
          </div>
        </div>
        <div class="detail-grid">
          <div><span>Teléfono</span><strong>{{ detalle.telefono || 'No indicado' }}</strong></div>
          <div><span>Dirección</span><strong>{{ detalle.direccion || 'No indicada' }}</strong></div>
          <div><span>Nombre comunidad</span><strong>{{ detalle.nombrePublico || 'Sin perfil público' }}</strong></div>
          <div><span>Registro</span><strong>{{ formatearFecha(detalle.fechaRegistro) }}</strong></div>
          <div v-if="esEspecialista(detalle)"><span>Tipo</span><strong>{{ detalle.tipoEspecialista || 'ESPECIALISTA' }}</strong></div>
          <div v-if="esEspecialista(detalle)"><span>Especialidad</span><strong>{{ detalle.especialidad || 'Sin especialidad' }}</strong></div>
        </div>
        <p v-if="detalle.biografia" class="detail-text"><b>Biografía:</b> {{ detalle.biografia }}</p>
        <p v-if="detalle.descripcionEspecialista" class="detail-text"><b>Descripción profesional:</b> {{ detalle.descripcionEspecialista }}</p>
      </section>
    </div>

    <div v-if="modalForm" class="modal-layer" @click.self="modalForm = false; modalError = ''">
      <section class="modal-card form-modal">
        <button class="modal-close" type="button" @click="modalForm = false; modalError = ''">×</button>
        <h2>{{ modoEdicion ? 'Editar especialista' : 'Crear especialista' }}</h2>
        <p>Estos usuarios aparecerán automáticamente en los privados profesionales del admin y del especialista/veterinario.</p>
        <div v-if="modalError" class="modal-alert-error" role="alert" aria-live="assertive">
          <i class="bi bi-exclamation-triangle-fill"></i>
          <span>{{ modalError }}</span>
        </div>
        <form class="specialist-form" @submit.prevent="guardarEspecialista">
          <label>Nombre<input v-model.trim="form.nombre" required maxlength="150" /></label>
          <label>Email<input v-model.trim="form.email" type="email" required maxlength="190" /></label>
          <label>{{ modoEdicion ? 'Nueva contraseña opcional' : 'Contraseña' }}<input v-model="form.password" type="password" :required="!modoEdicion" minlength="6" /></label>
          <label>Teléfono<input v-model.trim="form.telefono" maxlength="50" /></label>
          <label>Dirección<input v-model.trim="form.direccion" maxlength="190" /></label>
          <label>Tipo<select v-model="form.tipo"><option value="VETERINARIO">Veterinario</option><option value="ESPECIALISTA">Especialista</option></select></label>
          <label>Especialidad<input v-model.trim="form.especialidad" required maxlength="120" placeholder="Ej. Dermatología, Etología, Veterinaria general..." /></label>
          <label class="full">Descripción<textarea v-model.trim="form.descripcion" rows="4" maxlength="1000" placeholder="Información profesional visible para los clientes."></textarea></label>
          <div class="modal-actions">
            <button type="button" class="btn-light" @click="modalForm = false; modalError = ''">Cancelar</button>
            <button type="submit" class="btn-primary" :disabled="guardando">{{ guardando ? 'Guardando...' : 'Guardar especialista' }}</button>
          </div>
        </form>
      </section>
    </div>
  </div>
</template>

<style scoped>
.usuarios-admin{max-width:1220px;margin:0 auto;padding:32px 18px}.page-header{display:flex;justify-content:space-between;align-items:flex-start;gap:20px;margin-bottom:22px}.page-header h1{color:#198754;font-weight:950;margin:0}.page-header p{color:#667085;margin:6px 0 0;max-width:760px}.header-actions{display:flex;gap:10px;flex-wrap:wrap;justify-content:flex-end}.alert-ok,.alert-error{padding:14px 16px;border-radius:12px;font-weight:800;margin-bottom:16px}.alert-ok{background:#e7f7ed;color:#137346;border:1px solid #b8e8c9}.alert-error{background:#fdeaea;color:#b42318;border:1px solid #f5b5b5}.stats-grid{display:grid;grid-template-columns:repeat(5,1fr);gap:14px;margin-bottom:22px}.stat-card{background:white;border:1px solid #e4e7ec;box-shadow:0 8px 24px rgba(15,23,42,.05);border-radius:18px;padding:18px}.stat-card span{display:block;color:#667085;font-weight:800;margin-bottom:6px}.stat-card strong{font-size:1.9rem;color:#198754}.toolbar{background:white;border:1px solid #e4e7ec;border-radius:18px;padding:16px;margin-bottom:22px;box-shadow:0 8px 24px rgba(15,23,42,.04);display:grid;grid-template-columns:1fr 260px;gap:12px}.search-box{display:flex;align-items:center;gap:12px}.search-box i{color:#198754}.search-box input,.role-filter{width:100%;border:1px solid #e4e7ec;outline:none;border-radius:12px;padding:10px 12px;font-size:1rem}.search-box input{border:0}.search-box button{border:none;background:#eaf7ef;color:#198754;font-weight:900;border-radius:999px;padding:8px 12px}.loading,.empty{background:white;border:1px dashed #cfd8d3;color:#667085;padding:32px;text-align:center;border-radius:18px;font-weight:800}.loading p{margin-top:12px}.users-grid{display:grid;grid-template-columns:repeat(2,1fr);gap:18px}.user-card{background:white;border:1px solid #e4e7ec;border-radius:20px;padding:20px;box-shadow:0 8px 24px rgba(15,23,42,.05)}.user-top{display:flex;align-items:center;gap:14px;margin-bottom:18px}.avatar{width:52px;height:52px;border-radius:16px;background:linear-gradient(135deg,#198754,#43b581);color:white;display:grid;place-items:center;font-size:1.35rem;font-weight:950;overflow:hidden}.avatar.big{width:74px;height:74px;border-radius:24px;font-size:2rem}.avatar img{width:100%;height:100%;object-fit:cover}.user-main{flex:1;min-width:0}.user-main h3{margin:0;font-weight:950;color:#1f2937}.user-main p{margin:3px 0 0;color:#667085;overflow-wrap:anywhere}.user-main small{display:block;color:#198754;font-weight:900;margin-top:4px}.rol-badge{padding:7px 11px;border-radius:999px;font-size:.78rem;font-weight:950;white-space:nowrap}.rol-admin{background:#fee2e2;color:#991b1b}.rol-cliente{background:#dcfce7;color:#166534}.rol-especialista{background:#dbeafe;color:#1d4ed8}.rol-default{background:#e5e7eb;color:#374151}.user-info{display:grid;grid-template-columns:repeat(2,1fr);gap:12px}.user-info div,.detail-grid div{background:#f8faf9;border-radius:14px;padding:12px}.user-info span,.detail-grid span{display:block;color:#667085;font-size:.82rem;font-weight:900;margin-bottom:4px}.user-info strong,.detail-grid strong{overflow-wrap:anywhere}.roles-list{display:flex;flex-wrap:wrap;gap:8px;margin-top:14px}.roles-list span{background:#f2f4f7;color:#475467;border-radius:999px;padding:6px 10px;font-size:.78rem;font-weight:900}.user-actions{display:flex;flex-wrap:wrap;gap:8px;margin-top:16px}.btn-primary,.btn-outline,.btn-light,.btn-edit,.btn-danger{border:0;border-radius:12px;padding:10px 13px;font-weight:950;display:inline-flex;align-items:center;gap:7px}.btn-primary{background:#198754;color:white}.btn-outline{background:white;color:#198754;border:1px solid #198754}.btn-light{background:#f2f4f7;color:#344054}.btn-edit{background:#dbeafe;color:#1d4ed8}.btn-danger{background:#fee2e2;color:#991b1b}.btn-danger:disabled{opacity:.55}.modal-layer{position:fixed;inset:0;background:rgba(15,23,42,.55);z-index:3000;display:grid;place-items:center;padding:20px}.modal-card{background:#fff;border-radius:26px;box-shadow:0 24px 70px rgba(15,23,42,.28);width:min(760px,96vw);max-height:92vh;overflow:auto;padding:24px;position:relative}.modal-close{position:absolute;top:14px;right:14px;border:0;background:#f2f4f7;border-radius:999px;width:34px;height:34px;font-size:1.4rem;line-height:1}.detail-head{display:flex;align-items:center;gap:16px;margin-bottom:18px}.detail-head h2{margin:0;color:#198754;font-weight:950}.detail-head p{margin:4px 0;color:#667085}.detail-grid{display:grid;grid-template-columns:repeat(2,1fr);gap:12px}.detail-text{background:#f8faf9;border-radius:16px;padding:14px;margin:14px 0 0}.modal-alert-error{display:flex;align-items:flex-start;gap:10px;background:#fff1f0;color:#b42318;border:1px solid #f5b5b5;border-radius:14px;padding:12px 14px;font-weight:900;margin:12px 0 16px;line-height:1.35}.modal-alert-error i{font-size:1.1rem;margin-top:2px}.modal-alert-error span{overflow-wrap:anywhere}.form-modal h2{color:#198754;font-weight:950}.form-modal p{color:#667085}.specialist-form{display:grid;grid-template-columns:repeat(2,1fr);gap:12px}.specialist-form label{display:grid;gap:6px;font-weight:900;color:#344054}.specialist-form input,.specialist-form select,.specialist-form textarea{border:1px solid #d0d5dd;border-radius:12px;padding:10px 12px}.specialist-form .full{grid-column:1/-1}.modal-actions{grid-column:1/-1;display:flex;justify-content:flex-end;gap:10px;flex-wrap:wrap;margin-top:8px}@media(max-width:980px){.stats-grid{grid-template-columns:repeat(2,1fr)}.toolbar,.users-grid{grid-template-columns:1fr}.page-header{flex-direction:column}.specialist-form,.detail-grid{grid-template-columns:1fr}}@media(max-width:560px){.stats-grid{grid-template-columns:1fr}.user-top{align-items:flex-start}.rol-badge{white-space:normal}.user-info{grid-template-columns:1fr}}
</style>
