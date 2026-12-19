<template>
  <Teleport to="body">
    <div v-if="open" class="overlay" @mousedown.self="$emit('close')">
      <div class="modal" :class="size ? 'modal--' + size : ''">
        <div class="modal__head">
          <div><h3>{{ title }}</h3><div v-if="sub" class="sub">{{ sub }}</div></div>
          <button class="icon-btn" type="button" aria-label="关闭" @click="$emit('close')"><Icon name="close" :size="18" /></button>
        </div>
        <div class="modal__body"><slot /></div>
        <div v-if="$slots.foot" class="modal__foot"><slot name="foot" /></div>
      </div>
    </div>
  </Teleport>
</template>
<script setup>
import Icon from './Icon.vue'
defineProps({ open: Boolean, title: String, sub: String, size: { type: String, default: '' } })
defineEmits(['close'])
</script>
