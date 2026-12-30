<script setup lang="ts">
import { Search } from '@element-plus/icons-vue'
import { onMounted } from 'vue'
import { fetchProducts, setProductStatus, type ProductQuery } from '@/api/products'
import type { ProductRow } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import GoodsCell from '@/components/GoodsCell.vue'
import PriceTag from '@/components/PriceTag.vue'
import StatusTag from '@/components/StatusTag.vue'
import { confirmDanger, useAction } from '@/composables/useAction'
import { usePagedList } from '@/composables/usePagedList'
import { useCategoryStore } from '@/stores/category'
import { shortTime } from '@/utils/date'
import { PRODUCT_STATUS } from '@/utils/dict'
import { count } from '@/utils/format'

const categories = useCategoryStore()
const emptyQuery = (): ProductQuery => ({ keyword: '', categoryId: null, status: '' })
const { query, page, size, total, items, loading, error, load, search, reset } = usePagedList<
  ProductRow,
  ProductQuery
>(fetchProducts, emptyQuery)

onMounted(() => {
  void categories.ensure()
  void load()
})

const { run } = useAction()
async function toggle(row: ProductRow) {
  const off = row.status === 'ON'
  if (off && !(await confirmDanger('下架商品', `“${row.title}”下架后，用户搜不到也买不了，已经下的单不受影响。`, '下架'))) {
    return
  }
  const ok = await run(async () => {
    await setProductStatus(row.id, off ? 'OFF' : 'ON')
    return off ? '已下架' : '已上架'
  })
  if (ok) void load()
}
</script>

<template>
  <section class="sheet">
    <div class="filters">
      <el-input
        v-model.trim="query.keyword"
        placeholder="商品名或品牌"
        clearable
        :prefix-icon="Search"
        style="width: 240px"
        @keyup.enter="search"
        @clear="search"
      />
      <el-tree-select
        v-model="query.categoryId"
        :data="categories.tree"
        :props="{ label: 'name', children: 'children' }"
        node-key="id"
        check-strictly
        clearable
        filterable
        placeholder="全部类目"
        style="width: 180px"
        @change="search"
      />
      <el-radio-group v-model="query.status" @change="search">
        <el-radio-button value="">全部</el-radio-button>
        <el-radio-button value="ON">在售</el-radio-button>
        <el-radio-button value="OFF">已下架</el-radio-button>
      </el-radio-group>
      <el-button @click="search">查询</el-button>
      <el-button link @click="reset">清空条件</el-button>
      <span class="spacer" />
      <RouterLink v-slot="{ navigate }" to="/products/new" custom>
        <el-button type="primary" @click="navigate">新增商品</el-button>
      </RouterLink>
    </div>

    <el-table v-loading="loading" :data="items">
      <el-table-column label="商品" min-width="300">
        <template #default="{ row }: { row: ProductRow }">
          <RouterLink :to="`/products/${row.id}`" class="goods">
            <GoodsCell :art="row.art" :color="row.color" :title="row.title" :sub="row.brand" :seed="row.id" />
          </RouterLink>
        </template>
      </el-table-column>
      <el-table-column label="类目" prop="categoryName" width="110" />
      <el-table-column label="最低价" width="130">
        <template #default="{ row }: { row: ProductRow }"><PriceTag :fen="row.minPrice" plain /></template>
      </el-table-column>
      <el-table-column label="规格" width="76" align="right">
        <template #default="{ row }: { row: ProductRow }"><span class="num">{{ row.skuCount }}</span></template>
      </el-table-column>
      <el-table-column label="库存" width="100" align="right">
        <template #default="{ row }: { row: ProductRow }">
          <span class="num" :class="{ danger: row.stock < 10 }">{{ count(row.stock) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="销量" width="100" align="right">
        <template #default="{ row }: { row: ProductRow }"><span class="num">{{ count(row.sales) }}</span></template>
      </el-table-column>
      <el-table-column label="状态" width="110">
        <template #default="{ row }: { row: ProductRow }"><StatusTag :status="PRODUCT_STATUS[row.status]" /></template>
      </el-table-column>
      <el-table-column label="改动时间" width="120">
        <template #default="{ row }: { row: ProductRow }">
          <span class="num muted">{{ shortTime(row.updatedAt) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="120" align="right">
        <template #default="{ row }: { row: ProductRow }">
          <RouterLink :to="`/products/${row.id}`" class="edit">编辑</RouterLink>
          <el-button link :type="row.status === 'ON' ? 'danger' : 'primary'" @click="toggle(row)">
            {{ row.status === 'ON' ? '下架' : '上架' }}
          </el-button>
        </template>
      </el-table-column>
      <template #empty>
        <EmptyHint v-if="error" error title="商品没有加载出来" :detail="error" @retry="load" />
        <EmptyHint v-else-if="!loading" title="没有找到商品" detail="换个条件试试" />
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
.goods,
.edit {
  color: inherit;
  text-decoration: none;
}

.goods:hover,
.edit:hover {
  text-decoration: underline;
}

.edit {
  margin-right: 12px;
}
</style>
