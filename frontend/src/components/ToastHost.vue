<template>
  <Teleport to="body">
    <div class="toast-stack">
      <div v-for="t in toastState.items" :key="t.id" class="toast" :class="'toast--' + t.type">
        <Icon :name="t.type === 'success' ? 'check-circle' : t.type === 'danger' ? 'x-circle' : t.type === 'warn' ? 'alert-triangle' : 'info'" :size="18" />
        <span>{{ t.message }}</span>
      </div>
    </div>
  </Teleport>
</template>
<script setup>
import Icon from './Icon.vue'
import { toastState } from '../utils/toast'
</script>
