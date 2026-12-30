<script setup lang="ts">
import { Search, UploadFilled } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox, type UploadFile } from 'element-plus'
import { onMounted, reactive, ref } from 'vue'
import {
  batchSetStatus,
  fetchCategoryStats,
  queryProducts,
  uploadProductImage,
  type CategoryStat,
  type HitQuery,
  type ProductHit,
} from '@/api/products'
import type { OnOff } from '@/api/types'
import { useCategoryStore } from '@/stores/category'
import { getToken } from '@/utils/token'
import { count, money } from '@/utils/format'

const categories = useCategoryStore()

/** 页面上的筛选条件，价格按「元」填，发请求前换成「分」 */
const form = reactive({
  keyword: '',
  brand: '',
  categoryId: null as number | null,
  status: '' as OnOff | '',
  minYuan: '',
  maxYuan: '',
  sortBy: '' as HitQuery['sortBy'],
})

const page = ref(1)
const size = ref(10)
const total = ref(0)
const items = ref<ProductHit[]>([])
const loading = ref(false)
const error = ref('')
const selected = ref<ProductHit[]>([])
const stats = ref<CategoryStat[]>([])

function toHitQuery(): HitQuery {
  const yuanToFen = (text: string) => (text === '' ? null : Math.round(Number(text) * 100))
  return {
    keyword: form.keyword.trim() || undefined,
    brand: form.brand.trim() || undefined,
    categoryId: form.categoryId,
    status: form.status,
    minPrice: yuanToFen(form.minYuan),
    maxPrice: yuanToFen(form.maxYuan),
    sortBy: form.sortBy || undefined,
  }
}

async function load() {
  loading.value = true
  error.value = ''
  try {
    const result = await queryProducts({ ...toHitQuery(), page: page.value, size: size.value })
    items.value = result.items
    total.value = result.total
  } catch (e) {
    error.value = (e as Error).message
    items.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function search() {
  page.value = 1
  void load()
}

function reset() {
  Object.assign(form, { keyword: '', brand: '', categoryId: null, status: '', minYuan: '', maxYuan: '', sortBy: '' })
  search()
}

/** 顶部类目统计，走 ProductQueryMapper 的注解 SQL */
async function loadStats() {
  try {
    stats.value = (await fetchCategoryStats('ON')).slice(0, 6)
  } catch {
    stats.value = []
  }
}

async function toggleBatch(status: OnOff) {
  if (selected.value.length === 0) {
    ElMessage.warning('先在表格里勾选商品')
    return
  }
  const verb = status === 'ON' ? '上架' : '下架'
  try {
    await ElMessageBox.confirm(`把勾选的 ${selected.value.length} 件商品批量${verb}？`, `批量${verb}`, {
      type: status === 'ON' ? 'info' : 'warning',
      confirmButtonText: verb,
      cancelButtonText: '取消',
    })
  } catch {
    return
  }
  const changed = await batchSetStatus(selected.value.map((row) => row.id), status)
  ElMessage.success(`已${verb} ${changed} 件`)
  void load()
}

/** 导出 CSV：下载接口要带登录凭证，所以用 fetch 拿到二进制再触发保存 */
async function exportCsv() {
  const params = new URLSearchParams()
  const q = toHitQuery()
  Object.entries(q).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== '') params.append(key, String(value))
  })
  const response = await fetch(`/api/admin/products/export?${params.toString()}`, {
    headers: { Authorization: `Bearer ${getToken()}` },
  })
  if (!response.ok) {
    ElMessage.error(`导出失败（HTTP ${response.status}）`)
    return
  }
  const blob = await response.blob()
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.download = '商品清单.csv'
  link.click()
  URL.revokeObjectURL(url)
  ElMessage.success('已导出 商品清单.csv')
}

/** 主图上传：选中文件后直接 POST 给后端，成功后显示返回的访问地址 */
const uploadDialog = reactive({ visible: false, productId: 0, title: '', url: '' })
const uploading = ref(false)

function openUpload(row: ProductHit) {
  Object.assign(uploadDialog, { visible: true, productId: row.id, title: row.title, url: '' })
}

async function onFileChange(file: UploadFile) {
  const raw = file.raw
  if (!raw) return
  if (raw.size > 5 * 1024 * 1024) {
    ElMessage.error('图片不能超过 5MB')
    return
  }
  uploading.value = true
  try {
    const result = await uploadProductImage(uploadDialog.productId, raw)
    uploadDialog.url = result.url
    ElMessage.success(`上传成功：${result.name}`)
  } finally {
    uploading.value = false
  }
}

function categoryName(id: number) {
  return categories.byId.get(id)?.name ?? String(id)
}

onMounted(() => {
  void categories.ensure()
  void load()
  void loadStats()
})
</script>

<template>
  <section class="sheet query-sheet">
    <div class="filters">
      <el-input v-model.trim="form.keyword" placeholder="关键词：标题/品牌/副标题" clearable :prefix-icon="Search"
        style="width: 220px" @keyup.enter="search" />
      <el-input v-model.trim="form.brand" placeholder="品牌，精确匹配" clearable style="width: 140px"
        @keyup.enter="search" />
      <el-tree-select v-model="form.categoryId" :data="categories.tree" :props="{ label: 'name', children: 'children' }"
        node-key="id" check-strictly clearable filterable placeholder="全部类目" style="width: 160px" />
      <el-radio-group v-model="form.status">
        <el-radio-button value="">全部</el-radio-button>
        <el-radio-button value="ON">在售</el-radio-button>
        <el-radio-button value="OFF">已下架</el-radio-button>
      </el-radio-group>
      <el-input v-model.trim="form.minYuan" placeholder="最低价 (元)" style="width: 110px" @keyup.enter="search" />
      <span class="muted">—</span>
      <el-input v-model.trim="form.maxYuan" placeholder="最高价 (元)" style="width: 110px" @keyup.enter="search" />
      <el-select v-model="form.sortBy" placeholder="排序" clearable style="width: 120px">
        <el-option label="默认" value="" />
        <el-option label="价格从低到高" value="price" />
        <el-option label="销量从高到低" value="sales" />
        <el-option label="库存从高到低" value="stock" />
      </el-select>
      <el-button type="primary" @click="search">查询</el-button>
      <el-button link @click="reset">重置</el-button>
    </div>

    <div class="toolbar">
      <el-button :disabled="selected.length === 0" @click="toggleBatch('ON')">批量上架</el-button>
      <el-button :disabled="selected.length === 0" @click="toggleBatch('OFF')">批量下架</el-button>
      <el-button type="warning" plain :icon="UploadFilled" @click="exportCsv">导出 CSV</el-button>
      <span class="spacer" />
      <span class="muted small">{{ selected.length > 0 ? `已勾选 ${selected.length} 件` : '勾选后可批量改状态' }}</span>
    </div>

    <el-alert v-if="error" :title="`检索失败：${error}`" type="error" show-icon :closable="false" class="alert" />

    <el-table v-loading="loading" :data="items" @selection-change="(rows: ProductHit[]) => (selected = rows)">
      <el-table-column type="selection" width="44" />
      <el-table-column label="编号" prop="id" width="90">
        <template #default="{ row }: { row: ProductHit }"><span class="num">{{ row.id }}</span></template>
      </el-table-column>
      <el-table-column label="标题" prop="title" min-width="260" show-overflow-tooltip />
      <el-table-column label="品牌" prop="brand" width="90" />
      <el-table-column label="类目" width="100">
        <template #default="{ row }: { row: ProductHit }">{{ categoryName(row.categoryId) }}</template>
      </el-table-column>
      <el-table-column label="最低价" width="110" align="right">
        <template #default="{ row }: { row: ProductHit }"><span class="price">{{ money(row.minPrice) }}</span></template>
      </el-table-column>
      <el-table-column label="销量" width="90" align="right">
        <template #default="{ row }: { row: ProductHit }"><span class="num">{{ count(row.sales) }}</span></template>
      </el-table-column>
      <el-table-column label="规格数" width="80" align="right">
        <template #default="{ row }: { row: ProductHit }"><span class="num">{{ row.skuCount }}</span></template>
      </el-table-column>
      <el-table-column label="库存" width="100" align="right">
        <template #default="{ row }: { row: ProductHit }">
          <span class="num" :class="{ danger: row.stock < 10 }">{{ count(row.stock) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="86">
        <template #default="{ row }: { row: ProductHit }">
          <span class="gj-tag" :class="row.status === 'ON' ? 'tag-on' : 'tag-off'">
            {{ row.status === 'ON' ? '在售' : '已下架' }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="100" align="right">
        <template #default="{ row }: { row: ProductHit }">
          <el-button link type="primary" @click="openUpload(row)">传主图</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination v-model:current-page="page" v-model:page-size="size" :total="total"
        :page-sizes="[10, 20, 50]" layout="total, sizes, prev, pager, next" @current-change="load"
        @size-change="search" />
    </div>

    <div class="sheet-head stats-head">
      <h2>在售类目统计（Top 6）</h2>
      <span class="muted small">由 ProductQueryMapper.statsByCategory 的注解 SQL 聚合得到</span>
    </div>
    <el-table :data="stats" size="small" class="stats-table">
      <el-table-column label="类目" prop="categoryName" />
      <el-table-column label="在售商品数" prop="productCount" align="right" />
      <el-table-column label="累计销量" prop="sales" align="right" />
      <el-table-column label="最低价" align="right">
        <template #default="{ row }: { row: CategoryStat }">{{ money(row.minPrice) }}</template>
      </el-table-column>
    </el-table>

    <el-dialog v-model="uploadDialog.visible" title="上传商品主图" width="440px">
      <p class="muted small dialog-tip">商品 #{{ uploadDialog.productId }} · {{ uploadDialog.title }}</p>
      <el-upload drag :show-file-list="false" :auto-upload="false" :on-change="onFileChange"
        accept="image/png,image/jpeg,image/webp,image/gif">
        <el-icon class="el-icon--upload"><UploadFilled /></el-icon>
        <div class="el-upload__text">把图片拖到这里，或<em>点击选择</em></div>
        <template #tip>
          <div class="el-upload__tip">jpg / png / webp / gif，不超过 5MB</div>
        </template>
      </el-upload>
      <p v-if="uploading" class="muted">正在上传…</p>
      <p v-if="uploadDialog.url" class="upload-result">
        已保存，访问地址：<code>{{ uploadDialog.url }}</code>
      </p>
    </el-dialog>
  </section>
</template>

<style scoped>
.query-sheet {
  padding-bottom: 20px;
}

.toolbar {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 0 20px 12px;
}

.spacer {
  flex: 1;
}

.alert {
  margin: 0 20px 12px;
  width: auto;
}

.pager {
  display: flex;
  justify-content: flex-end;
  padding: 12px 20px;
}

.stats-head {
  padding-top: 4px;
}

.stats-table {
  width: auto;
  margin: 0 20px 4px;
}

.dialog-tip {
  margin-bottom: 10px;
}

.upload-result {
  margin-top: 10px;
  padding: 8px 10px;
  color: var(--gj-text);
  background: var(--gj-bg);
  border: 1px dashed var(--gj-line);
  word-break: break-all;
}

.tag-on {
  --hole: #ffffff;
  color: #1f7a4d;
  background: #e6f5ec;
}

.tag-off {
  --hole: #ffffff;
  color: #8a8a8a;
  background: #efefef;
}
</style>