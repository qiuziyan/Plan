<script setup lang="ts">
defineProps<{
  status: string
  text: string
}>()
</script>

<template>
  <span class="status-tag" :class="`status-${status}`">{{ text }}</span>
</template>
