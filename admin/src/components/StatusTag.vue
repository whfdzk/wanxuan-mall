<script setup lang="ts">
import type { StatusText } from '@/utils/dict'

defineProps<{ status: StatusText }>()
</script>

<template>
  <span class="gj-tag status-tag-root" :class="status.tone">{{ status.text }}</span>
</template>

<style scoped>
.status-tag-root {
  font-size: 12px;
}

.todo {
  color: var(--gj-ink);
  font-weight: 600;
  background: var(--gj-yellow);
}

.good {
  color: var(--gj-green);
  background: var(--gj-green-soft);
}

.warn {
  color: var(--gj-price);
  background: var(--gj-price-soft);
}

.mute {
  color: var(--gj-sub);
  background: var(--gj-mute);
}
</style>
