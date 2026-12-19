<template>
  <span class="icon-slot" v-html="svg"></span>
</template>
<script setup>
import { computed } from 'vue'
import { iconSvg } from '../utils/icons'
const props = defineProps({ name: { type: String, required: true }, size: { type: [Number, String], default: 20 }, cls: { type: String, default: '' } })
const svg = computed(() => iconSvg(props.name, Number(props.size), props.cls))
</script>
