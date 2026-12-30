<script setup lang="ts">
import { FullScreen } from '@element-plus/icons-vue'
import { computed, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchEvents } from '@/api/seckill'
import EmptyHint from '@/components/EmptyHint.vue'
import { useLoader } from '@/composables/useLoader'
import { toTimeText } from '@/utils/date'
import BoardOrders from './BoardOrders.vue'
import BoardSpeed from './BoardSpeed.vue'
import BoardStock from './BoardStock.vue'
import ReconcilePanel from './ReconcilePanel.vue'
import { useBoard } from './useBoard'

const route = useRoute()
const router = useRouter()

const { data: events, loading, error: listError, load: loadEvents } = useLoader(fetchEvents)
onMounted(loadEvents)

const itemId = ref<number | null>(Number(route.params.id) || null)
watch(
  () => route.params.id,
  (id) => {
    if (route.path.startsWith('/seckill-board')) itemId.value = Number(id) || itemId.value
  },
)

/** 直接点进看板、没说看哪件时，先看正在抢的，没有就看第一场 */
watch(events, (list) => {
  if (itemId.value !== null || !list) return
  const event = list.find((one) => one.state === 'RUNNING' && one.items.length) ?? list.find((one) => one.items.length)
  if (event) itemId.value = event.items[0].id
})

const choose = (id: number) => router.replace(`/seckill-board/${id}`)

const { board, error, auto, updatedAt, refresh } = useBoard(itemId)
const clock = computed(() => (updatedAt.value ? toTimeText(updatedAt.value).slice(11) : '—'))

// 投到大屏上时只留看板，菜单都收起来
const screen = ref<HTMLElement>()
function toggleFull() {
  if (document.fullscreenElement) void document.exitFullscreen()
  // 有的浏览器设置里禁止全屏，拒绝了也不影响看
  else screen.value?.requestFullscreen().catch(() => undefined)
}
</script>

<template>
  <section v-if="listError && itemId === null" class="sheet">
    <EmptyHint error title="场次没有加载出来" :detail="listError" @retry="loadEvents" />
  </section>
  <section v-else-if="itemId === null" v-loading="loading" class="sheet">
    <EmptyHint v-if="events" title="还没有秒杀商品" detail="先建一场秒杀，看板才有东西看">
      <el-button type="primary" size="small" @click="router.push('/seckill')">去建场次</el-button>
    </EmptyHint>
  </section>

  <div v-else ref="screen" class="screen">
    <div class="bar">
      <!-- 全屏时下拉层要留在看板里面，挂到 body 上会看不见 -->
      <el-select
        :model-value="itemId"
        :teleported="false"
        style="width: 380px"
        aria-label="看哪件商品"
        @change="choose"
      >
        <el-option-group v-for="event in events ?? []" :key="event.id" :label="event.name">
          <el-option
            v-for="item in event.items"
            :key="item.id"
            :value="item.id"
            :label="`${item.title} ${item.specText}`"
          />
        </el-option-group>
      </el-select>
      <span class="spacer" />
      <span v-if="error" class="danger small" role="alert">刷新失败：{{ error }}</span>
      <span class="num muted small">{{ clock }} 更新</span>
      <el-switch v-model="auto" active-text="每秒刷新" />
      <el-button @click="refresh">刷新</el-button>
      <el-button :icon="FullScreen" @click="toggleFull">全屏</el-button>
    </div>

    <section v-if="!board" v-loading="!error" class="sheet waiting">
      <EmptyHint v-if="error" error title="看板没有加载出来" :detail="error" @retry="refresh" />
    </section>
    <div v-else class="grid">
      <BoardStock class="stock-area" :board="board" />
      <BoardOrders :board="board" />
      <BoardSpeed :board="board" />
      <ReconcilePanel :item-id="itemId" :check="board.check" @done="refresh" />
    </div>
  </div>
</template>

<style scoped>
.screen {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.screen:fullscreen {
  padding: 24px;
  overflow: auto;
  background: var(--gj-bg);
}

.bar {
  display: flex;
  align-items: center;
  gap: 14px;
}

.bar .el-button + .el-button {
  margin-left: 0;
}

.waiting {
  min-height: 420px;
}

/* 左边一整块黑板写剩余件数，右边三块说订单、速度和对账 */
.grid {
  display: grid;
  grid-template-rows: auto 1fr auto;
  grid-template-columns: minmax(420px, 5fr) 7fr;
  gap: 16px;
}

.stock-area {
  grid-row: 1 / -1;
}
</style>
