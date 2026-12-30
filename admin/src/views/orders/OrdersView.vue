<script setup lang="ts">
import { Search } from '@element-plus/icons-vue'
import { onMounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { fetchOrders, type OrderQuery } from '@/api/orders'
import type { AdminOrder, OrderStatus } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import ProductArt from '@/components/ProductArt.vue'
import StatusTag from '@/components/StatusTag.vue'
import { usePagedList } from '@/composables/usePagedList'
import { shortTime } from '@/utils/date'
import { ORDER_STATUS, ORDER_TYPE } from '@/utils/dict'
import { money } from '@/utils/format'
import { useShip } from './useShip'

const route = useRoute()
const router = useRouter()
const emptyQuery = (): OrderQuery => ({ keyword: '', status: '', type: '' })
const list = usePagedList<AdminOrder, OrderQuery>(fetchOrders, emptyQuery)
const { query, page, size, total, items, loading, error, load, search, reset } = list

// 从首页点“待发货”过来时，条件在地址里
onMounted(() => {
  const { status } = route.query
  if (typeof status === 'string' && status in ORDER_STATUS) query.value.status = status as OrderStatus
  void load()
})

const { ship } = useShip(load)
const pieces = (order: AdminOrder) => order.items.reduce((sum, item) => sum + item.quantity, 0)
const open = (order: AdminOrder) => router.push(`/orders/${order.id}`)
</script>

<template>
  <section class="sheet orders-list">
    <div class="filters">
      <el-input
        v-model.trim="query.keyword"
        placeholder="订单号或手机号"
        clearable
        :prefix-icon="Search"
        style="width: 230px"
        @keyup.enter="search"
        @clear="search"
      />
      <el-radio-group v-model="query.status" @change="search">
        <el-radio-button value="">全部</el-radio-button>
        <el-radio-button v-for="(item, key) in ORDER_STATUS" :key="key" :value="key">{{ item.text }}</el-radio-button>
      </el-radio-group>
      <el-select v-model="query.type" style="width: 120px" aria-label="订单类型" @change="search">
        <el-option value="" label="所有类型" />
        <el-option v-for="(text, key) in ORDER_TYPE" :key="key" :value="key" :label="`${text}订单`" />
      </el-select>
      <el-button @click="search">查询</el-button>
      <el-button link @click="reset">清空条件</el-button>
    </div>

    <el-table v-loading="loading" :data="items" @row-click="open">
      <el-table-column label="订单号" min-width="190">
        <template #default="{ row }: { row: AdminOrder }">
          <span class="num">{{ row.orderNo }}</span>
          <span v-if="row.type === 'SECKILL'" class="kill">秒杀</span>
        </template>
      </el-table-column>
      <el-table-column label="商品" min-width="280">
        <template #default="{ row }: { row: AdminOrder }">
          <span class="goods">
            <ProductArt
              v-for="item in row.items.slice(0, 3)"
              :key="item.id"
              :art="item.art"
              :color="item.color"
              :seed="item.productId"
              :size="34"
            />
            <span class="title">{{ row.items[0]?.title }}</span>
            <span class="muted small">{{ row.items.length > 1 ? `等 ${row.items.length} 种，` : '' }}{{ pieces(row) }} 件</span>
          </span>
        </template>
      </el-table-column>
      <el-table-column label="手机号" width="124">
        <template #default="{ row }: { row: AdminOrder }"><span class="num">{{ row.phone }}</span></template>
      </el-table-column>
      <el-table-column label="实付（元）" width="130" align="right">
        <template #default="{ row }: { row: AdminOrder }">
          <p class="num strong">{{ money(row.payAmount) }}</p>
          <p v-if="row.refunded" class="num small danger">退 {{ money(row.refunded) }}</p>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="124">
        <template #default="{ row }: { row: AdminOrder }"><StatusTag :status="ORDER_STATUS[row.status]" /></template>
      </el-table-column>
      <el-table-column label="下单" width="116">
        <template #default="{ row }: { row: AdminOrder }">
          <span class="num muted">{{ shortTime(row.createdAt) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="116" align="right">
        <template #default="{ row }: { row: AdminOrder }">
          <el-button v-if="row.status === 'PAID'" link type="primary" @click.stop="ship(row)">发货</el-button>
          <el-button link type="primary" @click.stop="open(row)">详情</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <EmptyHint v-if="error" error title="订单没有加载出来" :detail="error" @retry="load" />
        <EmptyHint v-else-if="!loading" title="没有找到订单" detail="换个条件试试" />
      </template>
    </el-table>

    <div class="pager">
      <el-pagination
        v-model:current-page="page"
        v-model:page-size="size"
        :total="total"
        :page-sizes="[20, 50, 100]"
        layout="total, sizes, prev, pager, next"
        @current-change="load"
        @size-change="search"
      />
    </div>
  </section>
</template>

<style scoped>
.orders-list :deep(.el-table__row) {
  cursor: pointer;
}

.goods {
  display: flex;
  align-items: center;
  gap: 6px;
}

.title {
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.goods .muted {
  flex: none;
}

.kill {
  margin-left: 8px;
  color: var(--gj-price);
  font-size: 12px;
}
</style>
