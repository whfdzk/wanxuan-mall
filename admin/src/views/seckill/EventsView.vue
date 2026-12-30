<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { deleteEvent, fetchEvents } from '@/api/seckill'
import type { SeckillEvent } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import GoodsCell from '@/components/GoodsCell.vue'
import PriceTag from '@/components/PriceTag.vue'
import StatusTag from '@/components/StatusTag.vue'
import { confirmDanger, useAction } from '@/composables/useAction'
import { useLoader } from '@/composables/useLoader'
import { shortTime } from '@/utils/date'
import type { StatusText } from '@/utils/dict'
import { moneyShort } from '@/utils/format'
import EventDialog from './EventDialog.vue'

const { data: events, loading, error, load } = useLoader(fetchEvents)
onMounted(load)

const STATE: Record<SeckillEvent['state'], StatusText> = {
  COMING: { text: '还没开始', tone: 'warn' },
  RUNNING: { text: '正在抢', tone: 'todo' },
  ENDED: { text: '已结束', tone: 'mute' },
}

const dialogOpen = ref(false)

const { run } = useAction()
async function remove(event: SeckillEvent) {
  if (!(await confirmDanger('删除场次', `删掉“${event.name}”，划出来的货会还给普通库存。`, '删除'))) return
  const ok = await run(async () => {
    await deleteEvent(event.id)
    return '已删除'
  })
  if (ok) void load()
}

const soldPercent = (total: number, left: number) => (total > 0 ? ((total - left) / total) * 100 : 0)
</script>

<template>
  <div v-loading="loading && !events" class="events">
    <div>
      <el-button type="primary" @click="dialogOpen = true">新建场次</el-button>
      <el-button :loading="loading" @click="load">刷新</el-button>
    </div>

    <section v-if="error" class="sheet">
      <EmptyHint error title="场次没有加载出来" :detail="error" @retry="load" />
    </section>
    <section v-else-if="events && !events.length" class="sheet">
      <EmptyHint title="还没有秒杀场次" detail="建一场，挑几件商品，定好秒杀价和件数" />
    </section>

    <section v-for="event in events ?? []" :key="event.id" class="sheet">
      <div class="event-head">
        <StatusTag :status="STATE[event.state]" />
        <h2>{{ event.name }}</h2>
        <span class="num muted">{{ shortTime(event.startAt) }} 到 {{ shortTime(event.endAt) }}</span>
        <span class="spacer" />
        <el-button v-if="event.state === 'COMING'" link type="danger" @click="remove(event)">删除</el-button>
      </div>
      <el-table :data="event.items">
        <el-table-column label="商品" min-width="300">
          <template #default="{ row }: { row: SeckillEvent['items'][number] }">
            <GoodsCell :art="row.art" :color="row.color" :title="row.title" :sub="row.specText" :seed="row.productId" />
          </template>
        </el-table-column>
        <el-table-column label="秒杀价" width="200">
          <template #default="{ row }: { row: SeckillEvent['items'][number] }">
            <PriceTag :fen="row.price" />
            <del class="num muted small">{{ moneyShort(row.originPrice) }}</del>
          </template>
        </el-table-column>
        <el-table-column label="卖了多少" min-width="220">
          <template #default="{ row }: { row: SeckillEvent['items'][number] }">
            <div class="track"><i :style="{ width: `${soldPercent(row.total, row.left)}%` }" /></div>
            <p class="num small muted">拿出 {{ row.total }} 件，还剩 {{ row.left }} 件</p>
          </template>
        </el-table-column>
        <el-table-column width="110" align="right">
          <template #default="{ row }: { row: SeckillEvent['items'][number] }">
            <RouterLink class="board-link" :to="`/seckill-board/${row.id}`">看板</RouterLink>
          </template>
        </el-table-column>
      </el-table>
    </section>

    <EventDialog v-model="dialogOpen" @saved="load" />
  </div>
</template>

<style scoped>
.events {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-height: 300px;
}

.event-head {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 20px 8px 12px;
}

.event-head h2 {
  font-size: 16px;
  font-weight: 600;
}

del {
  margin-left: 8px;
}

.track {
  height: 10px;
  background: var(--gj-mute);
}

i {
  display: block;
  height: 100%;
  background: var(--gj-ink);
}

.board-link {
  color: var(--gj-ink);
}
</style>
