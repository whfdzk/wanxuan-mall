<script setup lang="ts">
import { ElMessage } from 'element-plus'
import { computed, ref, watch } from 'vue'
import { onBeforeRouteLeave, useRoute, useRouter } from 'vue-router'
import EmptyHint from '@/components/EmptyHint.vue'
import { confirmDanger, useAction } from '@/composables/useAction'
import { useCategoryStore } from '@/stores/category'
import AttrsEditor from './AttrsEditor.vue'
import ProductPreview from './ProductPreview.vue'
import SkuMatrix from './SkuMatrix.vue'
import SpecEditor from './SpecEditor.vue'
import type { Spec } from './specMatrix'
import { useProductDraft } from './useProductDraft'

const route = useRoute()
const router = useRouter()
const categories = useCategoryStore()
const { id, base, attrs, specs, rows, change, problem, setSpecs, reset, load, save } = useProductDraft()

const loading = ref(false)
const error = ref('')

async function open() {
  // 离开去别的页面时地址里的 id 也会变，那时候不用再加载
  if (!route.path.startsWith('/products/')) return
  loading.value = true
  error.value = ''
  try {
    await categories.ensure()
    reset()
    const productId = Number(route.params.id)
    if (productId > 0) await load(productId)
    remember()
  } catch (e) {
    error.value = (e as Error).message
  } finally {
    loading.value = false
  }
}

// 离开时要知道有没有改过。把整份内容变成一串字存下来，比一比就知道
let saved = ''
const snapshot = () => JSON.stringify([base.value, attrs.value, specs.value, rows.value])
const remember = () => (saved = snapshot())

onBeforeRouteLeave(async () => {
  if (error.value || snapshot() === saved) return true
  return confirmDanger('还没有保存', '离开后，刚才填的内容就没有了。', '不保存，离开')
})

// 新增和编辑是同一个组件，从一个商品跳到另一个时组件不会重建，要自己重新加载
watch(() => route.params.id, open, { immediate: true })

/** 商品图画什么由类目决定 */
const art = computed(() => categories.byId.get(base.value.categoryId ?? 0)?.art ?? 'box')
/** 一级类目只用来分组，不能直接挂商品 */
const categoryOptions = computed(() =>
  categories.tree.map((parent) => ({ ...parent, disabled: true, children: parent.children ?? [] })),
)

function changeSpecs(next: Spec[]) {
  const refused = setSpecs(next)
  if (refused) ElMessage.warning(refused)
}

const changeText = computed(() => {
  const { added, removed, repriced } = change.value
  const parts = []
  if (added) parts.push(`新增 ${added} 个规格`)
  if (removed) parts.push(`下架 ${removed} 个规格`)
  if (repriced) parts.push(`改 ${repriced} 个价格`)
  return parts.join('，')
})

const { busy, run } = useAction()
async function submit() {
  if (problem.value) {
    ElMessage.warning(problem.value)
    return
  }
  const { removed } = change.value
  if (
    removed > 0 &&
    !(await confirmDanger('有规格会下架', `${removed} 个规格不在表里了，保存后就买不到了。已经下的单不受影响。`, '保存'))
  ) {
    return
  }
  const ok = await run(async () => {
    await save()
    return '保存好了'
  })
  if (!ok) return
  remember()
  await router.push('/products')
}
</script>

<template>
  <section v-if="error" class="sheet">
    <EmptyHint error title="商品没有打开" :detail="error" @retry="open" />
  </section>
  <div v-else v-loading="loading" class="editor">
    <div class="left">
      <section class="sheet">
        <div class="sheet-head"><h2>基本信息</h2></div>
        <el-form class="sheet-body" label-width="72px" @submit.prevent>
          <el-form-item label="商品名" required>
            <el-input v-model.trim="base.title" maxlength="80" show-word-limit placeholder="品牌、品类、特点都写上，更容易被搜到" />
          </el-form-item>
          <el-form-item label="卖点">
            <el-input v-model.trim="base.subtitle" maxlength="120" placeholder="一句话说它好在哪" />
          </el-form-item>
          <div class="two">
            <el-form-item label="类目" required>
              <el-tree-select
                v-model="base.categoryId"
                :data="categoryOptions"
                :props="{ label: 'name', children: 'children', disabled: 'disabled' }"
                node-key="id"
                filterable
                placeholder="选到第二级"
                :no-data-text="categories.error || '还没有类目'"
              />
            </el-form-item>
            <el-form-item label="品牌" required>
              <el-input v-model.trim="base.brand" maxlength="20" />
            </el-form-item>
          </div>
          <el-form-item label="属性"><AttrsEditor v-model="attrs" /></el-form-item>
          <el-form-item label="状态">
            <el-switch v-model="base.status" active-value="ON" inactive-value="OFF" active-text="在售" inactive-text="下架" />
          </el-form-item>
        </el-form>
      </section>

      <section class="sheet">
        <div class="sheet-head">
          <h2>规格和价格</h2>
          <span class="muted small">先定有哪几种规格，下面会自动排出所有组合</span>
        </div>
        <div class="sheet-body">
          <SpecEditor :specs="specs" @change="changeSpecs" />
          <SkuMatrix class="matrix" :specs="specs" :rows="rows" />
        </div>
      </section>
    </div>

    <aside>
      <ProductPreview :base="base" :specs="specs" :rows="rows" :art="art" :seed="id ?? 0" />
      <div class="save">
        <p class="small" :class="problem ? 'danger' : 'muted'">
          {{ problem || changeText || '规格和价格没有变化' }}
        </p>
        <el-button type="primary" size="large" :loading="busy" @click="submit">保存</el-button>
        <el-button size="large" @click="router.push('/products')">返回列表</el-button>
      </div>
    </aside>
  </div>
</template>

<style scoped>
.editor {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 240px;
  gap: 24px;
  align-items: start;
}

.left {
  display: flex;
  flex-direction: column;
  gap: 16px;
  min-width: 0;
}

.two {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px;
}

.matrix {
  margin-top: 16px;
}

/* 规格多的时候左边很长，预览和保存按钮要一直看得见 */
aside {
  position: sticky;
  top: 0;
}

.save {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-top: 16px;
}

.save .el-button + .el-button {
  margin-left: 0;
}
</style>
