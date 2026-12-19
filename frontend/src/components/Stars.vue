<template>
  <span class="stars" :class="{ 'stars--lg': lg }" :aria-label="'评分 ' + rating">
    <Icon v-for="i in 5" :key="i" name="star" :size="lg ? 18 : 14" :cls="i <= Math.round(Number(rating || 0)) ? 'icon--star-on' : 'icon--star-off'" />
  </span>
</template>
<script setup>
import Icon from './Icon.vue'
defineProps({ rating: { type: [Number, String], default: 0 }, lg: Boolean })
</script>
