<script setup lang="ts">
import { ref, watch } from 'vue'
import { reconcile } from '@/api/seckill'
import type { ReconcileResult, SeckillBoard } from '@/api/types'
import { useAction } from '@/composables/useAction'

const props = defineProps<{ itemId: number; check: SeckillBoard['check'] }>()
const emit = defineEmits<{ done: [] }>()

const result = ref<ReconcileResult | null>(null)
watch(
  () => props.itemId,
  () => (result.value = null),
)

const { busy, run } = useAction()
async function start() {
  await run(async () => {
    result.value = await reconcile(props.itemId)
  })
  emit('done')
}
</script>

<template>
  <section class="sheet reconcile-panel" :class="{ wrong: !check.ok }">
    <div class="state">
      <svg width="40" height="40" viewBox="0 0 40 40" aria-hidden="true">
        <circle cx="20" cy="20" r="19" :fill="check.ok ? '#2F6B45' : '#D4380D'" />
        <path
          fill="none"
          stroke="#FFFFFF"
          stroke-width="3.5"
          stroke-linecap="round"
          stroke-linejoin="round"
          :d="check.ok ? 'M12 20.5l6 6 11-12' : 'M20 11v12M20 28.5v.1'"
        />
      </svg>
      <div role="status">
        <h2>{{ check.ok ? '账对得上' : '账对不上' }}</h2>
        <p class="muted">{{ check.text }}</p>
      </div>
    </div>
    <div class="action">
      <p v-if="result" class="num small">
        {{ result.text }}
        <span v-if="result.fixed" class="muted">（{{ result.before ?? '—' }} → {{ result.after ?? '—' }}）</span>
      </p>
      <el-button type="primary" size="large" :loading="busy" @click="start">对一次账</el-button>
    </div>
  </section>
</template>

<style scoped>
.reconcile-panel {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  padding: 18px 20px;
}

.wrong {
  border-color: var(--gj-price);
}

.state,
.action {
  display: flex;
  align-items: center;
  gap: 14px;
}

.state svg {
  flex: none;
}

h2 {
  font-size: 17px;
  font-weight: 600;
}
</style>
