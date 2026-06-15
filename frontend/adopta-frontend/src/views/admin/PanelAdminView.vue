<script setup></script>

<template>
  <div class="container my-4">

    <h1 class="text-success">
      <i class="bi bi-gear-fill"></i> Panel de administración
    </h1>

    <p>Bienvenido al panel de gestión del centro de adopción.</p>

    <div class="row mt-4">

      <!-- ANIMALES -->
      <div class="col-md-4 mb-3">
        <RouterLink to="/admin/animales" class="card text-decoration-none h-100">
          <div class="card-body text-center">
            <i class="bi bi-house-heart text-success" style="font-size: 2.5rem;"></i>
            <h4>Animales</h4>
            <p>Gestionar el catálogo (alta, baja, modificación, imágenes)</p>
          </div>
        </RouterLink>
      </div>

      <!-- SOLICITUDES -->
      <div class="col-md-4 mb-3">
        <RouterLink to="/admin/solicitudes" class="card text-decoration-none h-100">
          <div class="card-body text-center">
            <i class="bi bi-clipboard-heart text-success" style="font-size: 2.5rem;"></i>
            <h4>Solicitudes</h4>
            <p>Revisar y cambiar el estado de las solicitudes</p>
          </div>
        </RouterLink>
      </div>

      <!-- USUARIOS -->
      <div class="col-md-4 mb-3">
        <RouterLink to="/admin/usuarios" class="card text-decoration-none h-100">
          <div class="card-body text-center">
            <i class="bi bi-people text-success" style="font-size: 2.5rem;"></i>
            <h4>Usuarios</h4>
            <p>Gestionar usuarios registrados</p>
          </div>
        </RouterLink>
      </div>

      <!-- CITAS -->
      <div class="col-md-4 mb-3">
        <RouterLink to="/admin/citas" class="card text-decoration-none h-100">
          <div class="card-body text-center">
            <i class="bi bi-calendar-event text-success" style="font-size: 2.5rem;"></i>
            <h4>Citas</h4>
            <p>Programar citas con adoptantes y revisar solicitudes veterinarias</p>
          </div>
        </RouterLink>
      </div>

      <!-- ESPECIALISTAS -->
      <div class="col-md-4 mb-3">
        <RouterLink to="/admin/especialistas" class="card text-decoration-none h-100">
          <div class="card-body text-center">
            <i class="bi bi-person-badge text-success" style="font-size: 2.5rem;"></i>
            <h4>Especialistas</h4>
            <p>Gestionar veterinarios, especialistas, imágenes e historia profesional</p>
          </div>
        </RouterLink>
      </div>

      <!-- ESTADÍSTICAS -->
      <div class="col-md-4 mb-3">
        <RouterLink to="/admin/estadisticas" class="card text-decoration-none h-100">
          <div class="card-body text-center">
            <i class="bi bi-bar-chart text-success" style="font-size: 2.5rem;"></i>
            <h4>Estadísticas</h4>
            <p>Datos de actividad del centro</p>
          </div>
        </RouterLink>
      </div>

      <!-- NOTICIAS -->
      <div class="col-md-4 mb-3">
        <RouterLink to="/admin/noticias" class="card text-decoration-none h-100">
          <div class="card-body text-center">
            <i class="bi bi-newspaper text-success" style="font-size: 2.5rem;"></i>
            <h4>Noticias</h4>
            <p>Crear, editar y publicar noticias del centro</p>
          </div>
        </RouterLink>
      </div>

      <!-- 🛒 STORE -->
      <div class="col-md-4 mb-3">
        <RouterLink to="/admin/store" class="card text-decoration-none h-100">
          <div class="card-body text-center">
            <i class="bi bi-shop text-success" style="font-size: 2.5rem;"></i>
            <h4>Store</h4>
            <p>Gestionar productos de la tienda</p>
          </div>
        </RouterLink>
      </div>

      <!-- ❤️ DONACIONES -->
      <div class="col-md-4 mb-3">
        <RouterLink to="/admin/donaciones" class="card text-decoration-none h-100">
          <div class="card-body text-center">
            <i class="bi bi-heart-fill text-success" style="font-size: 2.5rem;"></i>
            <h4>Donaciones</h4>
            <p>Gestionar y revisar donaciones del centro</p>
          </div>
        </RouterLink>
      </div>


      <!-- COMUNIDAD -->
      <div class="col-md-4 mb-3">
        <RouterLink to="/admin/comunidad" class="card text-decoration-none h-100">
          <div class="card-body text-center">
            <i class="bi bi-chat-heart text-success" style="font-size: 2.5rem;"></i>
            <h4>Comunidad</h4>
            <p>Moderar chat general, privados, reportes, imágenes, GIFs y encuestas</p>
          </div>
        </RouterLink>
      </div>
    </div>
  </div>
</template>
