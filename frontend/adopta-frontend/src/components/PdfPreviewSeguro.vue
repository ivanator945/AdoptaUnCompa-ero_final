<template>
  <div class="pdf-preview secure-pdf-preview">
    <div v-if="cargando" class="pdf-status">Cargando vista previa segura del PDF...</div>
    <iframe
      v-else-if="blobUrl"
      :src="`${blobUrl}#toolbar=0&navpanes=0&scrollbar=1&view=FitH`"
      title="Vista previa PDF"
      sandbox="allow-same-origin allow-scripts"
      referrerpolicy="no-referrer"
    ></iframe>
    <div v-else class="pdf-status pdf-error">
      {{ error || 'No se pudo previsualizar este PDF.' }}
    </div>
    <span>Vista previa de PDF · descarga desactivada en la interfaz</span>
  </div>
</template>

<script setup>
import { onBeforeUnmount, ref, watch } from 'vue'
import { chatService } from '@/services/chatService'

const props = defineProps({
  url: { type: String, required: true },
  nombre: { type: String, default: 'documento.pdf' }
})

const blobUrl = ref('')
const cargando = ref(false)
const error = ref('')

function limpiarBlob() {
  if (blobUrl.value) {
    URL.revokeObjectURL(blobUrl.value)
    blobUrl.value = ''
  }
}

async function cargarPdf() {
  limpiarBlob()
  error.value = ''
  if (!props.url) return

  cargando.value = true
  try {
    blobUrl.value = await chatService.previsualizarArchivo(props.url)
  } catch (e) {
    error.value = e?.mensajeSeguro || e?.message || 'No se pudo cargar la vista previa protegida.'
  } finally {
    cargando.value = false
  }
}

watch(() => props.url, cargarPdf, { immediate: true })
onBeforeUnmount(limpiarBlob)
</script>
