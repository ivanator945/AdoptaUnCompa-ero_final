<script setup>
import HeaderMenu from './components/HeaderMenu.vue'
import PieContacto from './components/PieContacto.vue'
import AsistentePersonal from './components/AsistentePersonal.vue'
</script>

<template>
  <div id="app-wrapper">

    <HeaderMenu />

    <main class="main-content">
      <RouterView />
    </main>

    <PieContacto />

    <AsistentePersonal />

  </div>
</template>

<style scoped>
#app-wrapper {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
}

.main-content {
  flex: 1;
  padding-bottom: 60px;
}
</style>