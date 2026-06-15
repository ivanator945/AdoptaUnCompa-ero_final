<script setup>
import { computed, ref, watch } from 'vue'

const props = defineProps({
  animal: { type: Object, required: true },
  esFavorito: { type: Boolean, default: false },
  mostrarBotonFavorito: { type: Boolean, default: false }
})

const emit = defineEmits(['toggle-favorito', 'ver-ficha'])

const indiceImagen = ref(0)

const normalizarImagen = (valor) => {
  if (!valor) return ''

  if (typeof valor === 'object') {
    return normalizarImagen(
      valor.urlCompleta ||
      valor.urlImagen ||
      valor.nombreArchivo ||
      valor.imagen ||
      valor.imagenPrincipal ||
      ''
    )
  }

  const img = String(valor).trim()

  if (!img) return ''

  if (
    img.startsWith('http://') ||
    img.startsWith('https://') ||
    img.startsWith('data:image')
  ) {
    return img
  }

  if (img.startsWith('/uploads/')) {
    return `http://localhost:8080${img}`
  }

  if (img.startsWith('uploads/')) {
    return `http://localhost:8080/${img}`
  }

  return `http://localhost:8080/uploads/${img}`
}

const imagenesAnimal = computed(() => {
  const imagenes = []

  const agregar = (valor) => {
    const img = normalizarImagen(valor)

    if (img && !imagenes.includes(img)) {
      imagenes.push(img)
    }
  }

  agregar(props.animal.imagenPrincipal)
  agregar(props.animal.imagen)
  agregar(props.animal.imagenUrl)
  agregar(props.animal.urlImagen)

  const raw = props.animal.imagenes

  if (Array.isArray(raw)) {
    raw.forEach(agregar)
  } else if (typeof raw === 'string' && raw.trim()) {
    const texto = raw.trim()

    try {
      const parsed = JSON.parse(texto)

      if (Array.isArray(parsed)) {
        parsed.forEach(agregar)
      } else {
        agregar(parsed)
      }
    } catch {
      texto
        .split(/[,;\n]/)
        .map((x) => x.trim())
        .filter(Boolean)
        .forEach(agregar)
    }
  }

  if (imagenes.length === 0) {
    imagenes.push('/img/perrera.jpg')
  }

  return imagenes
})

const imagenUrl = computed(() => {
  const imagenes = imagenesAnimal.value
  const index = Math.min(Math.max(0, indiceImagen.value), imagenes.length - 1)

  return imagenes[index] || '/img/perrera.jpg'
})

watch(
  () => props.animal?.idAnimal,
  () => {
    indiceImagen.value = 0
  }
)

const moverImagen = (direccion) => {
  if (imagenesAnimal.value.length <= 1) return

  indiceImagen.value =
    (indiceImagen.value + direccion + imagenesAnimal.value.length) %
    imagenesAnimal.value.length
}

const irAImagen = (index) => {
  indiceImagen.value = index
}

const claseBadge = computed(() => {
  switch (props.animal.estado) {
    case 'DISPONIBLE': return 'badge-disponible'
    case 'RESERVADO': return 'badge-reservado'
    case 'ADOPTADO': return 'badge-adoptado'
    default: return 'badge-neutro'
  }
})

const etiquetaEstado = computed(() => {
  switch (props.animal.estado) {
    case 'DISPONIBLE': return 'Disponible'
    case 'RESERVADO': return 'Reservado'
    case 'ADOPTADO': return 'Adoptado'
    default: return props.animal.estado || 'Sin estado'
  }
})

const descripcionCorta = computed(() => {
  const texto = props.animal.personalidad || props.animal.descripcion || 'Sin descripción disponible.'
  return texto.length > 92 ? texto.slice(0, 92) + '…' : texto
})

const puedeSolicitar = computed(() => props.animal.estado === 'DISPONIBLE')
</script>

<template>
  <article class="tarjeta-animal">
    <div class="tarjeta-img">
      <img
        :src="imagenUrl"
        :alt="animal.nombre"
      />

      <template v-if="imagenesAnimal.length > 1">
        <button
          type="button"
          class="carousel-btn carousel-btn-prev"
          aria-label="Imagen anterior"
          @click.stop="moverImagen(-1)"
        >
          ‹
        </button>

        <button
          type="button"
          class="carousel-btn carousel-btn-next"
          aria-label="Imagen siguiente"
          @click.stop="moverImagen(1)"
        >
          ›
        </button>

        <span class="carousel-counter">
          {{ indiceImagen + 1 }}/{{ imagenesAnimal.length }}
        </span>

        <div class="carousel-dots">
          <button
            v-for="(_, index) in imagenesAnimal"
            :key="index"
            type="button"
            class="carousel-dot"
            :class="{ active: indiceImagen === index }"
            :aria-label="`Ver imagen ${index + 1}`"
            @click.stop="irAImagen(index)"
          ></button>
        </div>
      </template>

      <span
        class="badge-estado"
        :class="claseBadge"
      >
        {{ etiquetaEstado }}
      </span>

      <button
        v-if="mostrarBotonFavorito"
        type="button"
        class="btn-fav-floating"
        :class="{ activo: esFavorito }"
        :aria-label="esFavorito ? 'Quitar de favoritos' : 'Añadir a favoritos'"
        @click.stop="emit('toggle-favorito', animal.idAnimal)"
      >
        <i :class="esFavorito ? 'bi bi-heart-fill' : 'bi bi-heart'"></i>
      </button>
    </div>

    <div class="tarjeta-body">
      <div class="animal-head">
        <h3>{{ animal.nombre }}</h3>
        <span v-if="animal.edad !== null && animal.edad !== undefined">
          {{ animal.edad }} años
        </span>
      </div>

      <div class="animal-meta">
        <span v-if="animal.especie">
          <i class="bi bi-tag"></i>
          {{ animal.especie }}
        </span>

        <span v-if="animal.tamano">
          <i class="bi bi-arrows-angle-expand"></i>
          {{ animal.tamano }}
        </span>
      </div>

      <p class="descripcion">
        {{ descripcionCorta }}
      </p>

      <div class="acciones">
        <button
          type="button"
          class="btn-ver"
          @click="emit('ver-ficha', animal.idAnimal)"
        >
          <i class="bi bi-eye"></i>
          Ver ficha
        </button>

        <span
          v-if="!puedeSolicitar"
          class="estado-info"
        >
          {{ animal.estado === 'ADOPTADO' ? 'Ya adoptado' : 'En proceso' }}
        </span>
      </div>
    </div>
  </article>
</template>

<style scoped>
.tarjeta-animal {
  background: white;
  border: 1px solid #e4e7ec;
  border-radius: 26px;
  overflow: hidden;
  box-shadow: 0 14px 34px rgba(15, 23, 42, 0.08);
  transition: transform 0.18s ease, box-shadow 0.18s ease;
  display: flex;
  flex-direction: column;
  min-height: 100%;
}

.tarjeta-animal:hover {
  transform: translateY(-5px);
  box-shadow: 0 24px 52px rgba(15, 23, 42, 0.14);
}

.tarjeta-img {
  position: relative;
  height: 220px;
  overflow: hidden;
  background: #eaf7ef;
}

.tarjeta-img img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  transition: transform 0.3s ease;
}

.tarjeta-animal:hover .tarjeta-img img {
  transform: scale(1.04);
}

.carousel-btn {
  position: absolute;
  top: 50%;
  transform: translateY(-50%);
  width: 34px;
  height: 34px;
  border: 0;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.92);
  color: #198754;
  font-size: 1.6rem;
  font-weight: 900;
  line-height: 1;
  display: grid;
  place-items: center;
  box-shadow: 0 8px 20px rgba(15, 23, 42, 0.18);
  z-index: 3;
}

.carousel-btn-prev {
  left: 12px;
}

.carousel-btn-next {
  right: 12px;
}

.carousel-counter {
  position: absolute;
  right: 14px;
  bottom: 14px;
  background: rgba(15, 23, 42, 0.72);
  color: white;
  border-radius: 999px;
  padding: 4px 9px;
  font-size: 0.75rem;
  font-weight: 900;
  z-index: 3;
}

.carousel-dots {
  position: absolute;
  left: 50%;
  bottom: 15px;
  transform: translateX(-50%);
  display: flex;
  gap: 5px;
  z-index: 3;
}

.carousel-dot {
  width: 8px;
  height: 8px;
  border: 0;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.65);
  padding: 0;
}

.carousel-dot.active {
  background: white;
  transform: scale(1.22);
}

.badge-estado {
  position: absolute;
  top: 14px;
  left: 14px;
  padding: 7px 12px;
  border-radius: 999px;
  color: white;
  font-size: 0.76rem;
  font-weight: 950;
  text-transform: uppercase;
  letter-spacing: 0.03em;
  box-shadow: 0 8px 20px rgba(15, 23, 42, 0.16);
  z-index: 4;
}

.badge-disponible {
  background: #198754;
}

.badge-reservado {
  background: #f59f00;
}

.badge-adoptado {
  background: #667085;
}

.badge-neutro {
  background: #344054;
}

.btn-fav-floating {
  position: absolute;
  top: 12px;
  right: 12px;
  width: 42px;
  height: 42px;
  border: 0;
  border-radius: 50%;
  display: grid;
  place-items: center;
  background: rgba(255, 255, 255, 0.94);
  color: #dc3545;
  box-shadow: 0 8px 22px rgba(15, 23, 42, 0.18);
  transition: all 0.18s ease;
  z-index: 5;
}

.btn-fav-floating:hover,
.btn-fav-floating.activo {
  background: #dc3545;
  color: white;
}

.tarjeta-body {
  padding: 20px;
  flex: 1;
  display: flex;
  flex-direction: column;
}

.animal-head {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: flex-start;
  margin-bottom: 10px;
}

.animal-head h3 {
  margin: 0;
  color: #198754;
  font-size: 1.55rem;
  font-weight: 950;
}

.animal-head span {
  background: #eaf7ef;
  color: #198754;
  border-radius: 999px;
  padding: 5px 10px;
  font-weight: 900;
  font-size: 0.8rem;
  white-space: nowrap;
}

.animal-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.animal-meta span {
  color: #475467;
  font-weight: 750;
  font-size: 0.9rem;
  display: inline-flex;
  align-items: center;
  gap: 5px;
}

.descripcion {
  color: #344054;
  line-height: 1.55;
  margin-bottom: 18px;
  flex: 1;
}

.acciones {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  align-items: center;
}

.btn-ver {
  border: 0;
  background: linear-gradient(135deg, #198754, #43b581);
  color: white;
  border-radius: 999px;
  padding: 11px 18px;
  font-weight: 950;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.btn-ver:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 24px rgba(25, 135, 84, 0.22);
}

.estado-info {
  color: #667085;
  font-weight: 850;
  font-size: 0.85rem;
}

@media (max-width: 768px) {
  .tarjeta-img {
    height: 200px;
  }

  .acciones {
    flex-direction: column;
    align-items: stretch;
  }

  .btn-ver {
    justify-content: center;
  }
}
</style>
