<script setup>
import { computed, ref, nextTick } from 'vue'
import { useRouter } from 'vue-router'
import { asistenteService } from '@/services/asistenteService'
import { authStore } from '@/stores/auth'

const router = useRouter()

const abierto = ref(false)
const mensaje = ref('')
const cargando = ref(false)
const idConversacion = ref(null)
const contenedorMensajes = ref(null)

const esAdmin = computed(() => {
  return authStore.esAdmin && authStore.esAdmin()
})

const preguntasCliente = [
  '¿Cómo va mi solicitud de adopción?',
  '¿Tengo que subir algún PDF firmado?',
  'Ver mis pedidos',
  'Quiero hacer una donación',
  '¿Qué animales hay disponibles?',
  'Ver mis favoritos'
]

const preguntasAdmin = [
  'Dame resumen admin',
  'Gestionar solicitudes pendientes',
  'Ver documentos firmados recibidos',
  'Ver donaciones recientes',
  'Gestionar animales',
  'Ver pedidos recientes'
]

const preguntasSugeridas = computed(() => {
  return esAdmin.value ? preguntasAdmin : preguntasCliente
})

const mensajes = ref([
  {
    rol: 'ASISTENTE',
    texto: 'Hola, soy Compi 🐾. Soy tu asistente personal de Adopta un Compañero. Puedo ayudarte con la web y mostrarte opciones clicables.'
  }
])

const scrollAbajo = async () => {
  await nextTick()

  if (contenedorMensajes.value) {
    contenedorMensajes.value.scrollTop = contenedorMensajes.value.scrollHeight
  }
}

const enviarTexto = async (texto) => {
  if (!texto.trim()) {
    return
  }

  if (!authStore.state.autenticado) {
    mensajes.value.push({
      rol: 'ASISTENTE',
      texto: 'Para ayudarte con tus datos necesito que inicies sesión.'
    })

    router.push('/login')
    return
  }

  mensajes.value.push({
    rol: 'USUARIO',
    texto
  })

  mensaje.value = ''
  cargando.value = true

  await scrollAbajo()

  try {
    const resp = await asistenteService.enviarMensaje(
      texto,
      idConversacion.value,
      esAdmin.value ? 'ADMIN' : 'USUARIO'
    )

    idConversacion.value = resp.data.idConversacion

    mensajes.value.push({
      rol: 'ASISTENTE',
      texto: resp.data.respuesta,
      acciones: resp.data.acciones || []
    })

  } catch (e) {
    // Log desactivado para no mostrar datos internos en consola

    mensajes.value.push({
      rol: 'ASISTENTE',
      texto: 'No he podido consultar la información ahora mismo. Revisa tu sesión o inténtalo de nuevo.'
    })

  } finally {
    cargando.value = false
    await scrollAbajo()
  }
}

const enviar = async () => {
  await enviarTexto(mensaje.value)
}

const usarSugerencia = async (texto) => {
  await enviarTexto(texto)
}

const ejecutarAccion = (accion) => {
  if (accion.ruta) {
    router.push(accion.ruta)
    abierto.value = false
  }
}
</script>

<template>
  <div>
    <button
      class="asistente-boton"
      @click="abierto = !abierto"
    >
      💬
    </button>

    <div
      v-if="abierto"
      class="asistente-panel"
    >
      <div class="asistente-header">
        <div>
          <strong>Compi</strong>
          <small v-if="esAdmin"> Panel admin</small>
          <small v-else> Asistente personal</small>
        </div>

        <button @click="abierto = false">
          ×
        </button>
      </div>

      <div
        ref="contenedorMensajes"
        class="asistente-mensajes"
      >
        <div class="sugerencias">
          <button
            v-for="p in preguntasSugeridas"
            :key="p"
            class="sugerencia"
            @click="usarSugerencia(p)"
          >
            {{ p }}
          </button>
        </div>

        <div
          v-for="(m, i) in mensajes"
          :key="i"
          class="mensaje"
          :class="m.rol === 'USUARIO' ? 'usuario' : 'asistente'"
        >
          <div class="mensaje-texto">
            {{ m.texto }}
          </div>

          <div
            v-if="m.acciones && m.acciones.length"
            class="acciones"
          >
            <button
              v-for="(a, index) in m.acciones"
              :key="index"
              class="btn btn-sm btn-success mt-2 me-2"
              @click="ejecutarAccion(a)"
            >
              {{ a.texto }}
            </button>
          </div>
        </div>

        <div
          v-if="cargando"
          class="mensaje asistente"
        >
          Consultando información segura...
        </div>
      </div>

      <div class="asistente-input">
        <input
          v-model="mensaje"
          class="form-control"
          placeholder="Escribe o pulsa una sugerencia..."
          @keyup.enter="enviar"
        />

        <button
          class="btn btn-success"
          @click="enviar"
        >
          Enviar
        </button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.asistente-boton {
  position: fixed;
  right: 25px;
  bottom: 25px;
  width: 62px;
  height: 62px;
  border-radius: 50%;
  background: #198754;
  color: white;
  border: none;
  font-size: 28px;
  z-index: 3000;
  box-shadow: 0 4px 14px rgba(0,0,0,0.3);
}

.asistente-panel {
  position: fixed;
  right: 25px;
  bottom: 100px;
  width: 420px;
  max-width: calc(100vw - 40px);
  height: 590px;
  background: white;
  border-radius: 18px;
  z-index: 3000;
  box-shadow: 0 5px 22px rgba(0,0,0,0.28);
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.asistente-header {
  background: #198754;
  color: white;
  padding: 12px 15px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.asistente-header small {
  opacity: 0.9;
  margin-left: 5px;
}

.asistente-header button {
  background: transparent;
  color: white;
  border: none;
  font-size: 26px;
}

.asistente-mensajes {
  flex: 1;
  padding: 15px;
  overflow-y: auto;
  background: #f8f9fa;
}

.sugerencias {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 15px;
}

.sugerencia {
  border: 1px solid #198754;
  color: #198754;
  background: white;
  border-radius: 20px;
  padding: 6px 10px;
  font-size: 13px;
  cursor: pointer;
}

.sugerencia:hover {
  background: #198754;
  color: white;
}

.mensaje {
  margin-bottom: 12px;
  padding: 10px 12px;
  border-radius: 12px;
  font-size: 14px;
  white-space: pre-line;
}

.mensaje.usuario {
  background: #d1e7dd;
  margin-left: 35px;
}

.mensaje.asistente {
  background: white;
  margin-right: 35px;
  border: 1px solid #ddd;
}

.asistente-input {
  padding: 10px;
  display: flex;
  gap: 8px;
  border-top: 1px solid #ddd;
  background: white;
}
</style>
