<script setup lang="ts">
import { Search } from '@element-plus/icons-vue'
import { onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { fetchStocks, type StockQuery } from '@/api/stocks'
import type { Stock } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import GoodsCell from '@/components/GoodsCell.vue'
import { usePagedList } from '@/composables/usePagedList'
import { count, money } from '@/utils/format'
import AdjustDialog from './AdjustDialog.vue'
import StockLogs from './StockLogs.vue'

const route = useRoute()
const list = usePagedList<Stock, StockQuery>(fetchStocks, () => ({ keyword: '', low: false }))
const { query, page, size, total, items, loading, error, load, search, reset } = list

// 从首页点“快卖完了”过来时，直接只看低库存
onMounted(() => {
  query.value.low = route.query.low === '1'
  void load()
})

const LOW = 10
const picked = ref<Stock | null>(null)
const adjusting = ref(false)
const viewing = ref(false)

function adjust(row: Stock) {
  picked.value = row
  adjusting.value = true
}
function view(row: Stock) {
  picked.value = row
  viewing.value = true
}
</script>

<template>
  <section class="sheet">
    <div class="filters">
      <el-input
        v-model.trim="query.keyword"
        placeholder="商品名"
        clearable
        :prefix-icon="Search"
        style="width: 260px"
        @keyup.enter="search"
        @clear="search"
      />
      <el-checkbox v-model="query.low" label="只看 10 件以下的" @change="search" />
      <el-button @click="search">查询</el-button>
      <el-button link @click="reset">清空条件</el-button>
    </div>

    <el-table v-loading="loading" :data="items">
      <el-table-column label="商品" min-width="320">
        <template #default="{ row }: { row: Stock }">
          <GoodsCell :art="row.art" :color="row.color" :title="row.title" :sub="row.specText" :seed="row.productId" />
        </template>
      </el-table-column>
      <el-table-column label="单价（元）" width="130" align="right">
        <template #default="{ row }: { row: Stock }"><span class="num">{{ money(row.price) }}</span></template>
      </el-table-column>
      <el-table-column label="卖出" width="110" align="right">
        <template #default="{ row }: { row: Stock }"><span class="num">{{ count(row.sold) }}</span></template>
      </el-table-column>
      <el-table-column label="库存" width="170" align="right">
        <template #default="{ row }: { row: Stock }">
          <span v-if="row.stock <= 0" class="low">{{ row.stock < 0 ? '卖超了' : '卖完了' }}</span>
          <span v-else-if="row.stock < LOW" class="low">快没了</span>
          <span class="num left" :class="{ danger: row.stock < LOW }">{{ count(row.stock) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="150" align="right">
        <template #default="{ row }: { row: Stock }">
          <el-button link type="primary" @click="adjust(row)">调整</el-button>
          <el-button link type="primary" @click="view(row)">看流水</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <EmptyHint v-if="error" error title="库存没有加载出来" :detail="error" @retry="load" />
        <EmptyHint v-else-if="!loading && query.low" title="没有快卖完的规格" detail="都在 10 件以上" />
        <EmptyHint v-else-if="!loading" title="没有找到规格" detail="换个词试试" />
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

    <AdjustDialog v-model="adjusting" :stock="picked" @saved="load" />
    <StockLogs v-model="viewing" :stock="picked" />
  </section>
</template>

<style scoped>
.low {
  margin-right: 10px;
  color: var(--gj-price);
  font-size: 12px;
}

.left {
  display: inline-block;
  min-width: 52px;
  font-size: 15px;
  font-weight: 600;
}
</style>
