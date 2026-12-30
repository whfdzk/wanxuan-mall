<script setup lang="ts">
/** 万选的标志：一张切了角、打了孔的价签 */
withDefaults(defineProps<{ size?: number }>(), { size: 30 })
</script>

<template>
  <svg :width="size" :height="size" viewBox="0 0 48 48" aria-hidden="true">
    <path fill="#1D1D1F" d="M17 6h24a3 3 0 0 1 3 3v30a3 3 0 0 1-3 3H7a3 3 0 0 1-3-3V19z" />
    <path fill="#FFCF33" d="M18.2 9H40a1 1 0 0 1 1 1v28a1 1 0 0 1-1 1H8a1 1 0 0 1-1-1V20.2z" />
    <circle cx="17" cy="19" r="3.4" fill="#1D1D1F" />
    <path fill="none" stroke="#1D1D1F" stroke-width="3.4" stroke-linecap="round" d="M16 31.5h17M26 16.5h8" />
  </svg>
</template>
