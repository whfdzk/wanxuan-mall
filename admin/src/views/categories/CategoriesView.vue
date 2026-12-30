<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { deleteCategory } from '@/api/categories'
import type { Category } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import ProductArt from '@/components/ProductArt.vue'
import { confirmDanger, useAction } from '@/composables/useAction'
import { useCategoryStore } from '@/stores/category'
import { count } from '@/utils/format'
import CategoryDialog from './CategoryDialog.vue'

const store = useCategoryStore()
const loading = ref(false)

async function load() {
  loading.value = true
  // 这一页要看最新的商品数，每次进来都重新取
  await store.reload()
  loading.value = false
}
onMounted(load)

const dialogOpen = ref(false)
const parent = ref<Category | null>(null)
const editing = ref<Category | null>(null)
function open(parentOf: Category | null, target: Category | null) {
  parent.value = parentOf
  editing.value = target
  dialogOpen.value = true
}

const { run } = useAction()

/** 删不掉的先说明白，不用等后端报错 */
function whyKeep(item: Category): string {
  if (item.children?.length) return '下面还有类目，删不了'
  return item.productCount > 0 ? '里面还有商品，删不了' : ''
}

async function remove(item: Category) {
  if (!(await confirmDanger('删除类目', `删掉“${item.name}”，不能恢复。`, '删除'))) return
  const ok = await run(async () => {
    await deleteCategory(item.id)
    return '已删除'
  })
  if (ok) void load()
}
</script>

<template>
  <div v-loading="loading && !store.tree.length" class="categories">
    <div class="bar">
      <el-button type="primary" @click="open(null, null)">新增一级类目</el-button>
    </div>

    <section v-if="store.error" class="sheet">
      <EmptyHint error title="类目没有加载出来" :detail="store.error" @retry="load" />
    </section>
    <section v-else-if="!store.tree.length && !loading" class="sheet">
      <EmptyHint title="还没有类目" detail="先建一级，再在下面建二级" />
    </section>

    <section v-for="top in store.tree" :key="top.id" class="sheet group">
      <header>
        <ProductArt :art="top.art" :seed="top.id" :size="44" />
        <h2>{{ top.name }}</h2>
        <p class="muted small">排序 {{ top.sort }}，{{ count(top.productCount) }} 件商品</p>
        <div class="acts">
          <el-button link type="primary" @click="open(null, top)">编辑</el-button>
          <el-button link type="danger" :disabled="!!whyKeep(top)" :title="whyKeep(top)" @click="remove(top)">
            删除
          </el-button>
        </div>
      </header>
      <ul>
        <li v-for="child in top.children ?? []" :key="child.id">
          <ProductArt :art="child.art" :seed="child.id" :size="36" />
          <span class="words">
            <strong>{{ child.name }}</strong>
            <span class="muted small num">{{ count(child.productCount) }} 件</span>
          </span>
          <span class="acts">
            <el-button link type="primary" size="small" @click="open(top, child)">编辑</el-button>
            <el-button
              link
              type="danger"
              size="small"
              :disabled="!!whyKeep(child)"
              :title="whyKeep(child)"
              @click="remove(child)"
            >
              删除
            </el-button>
          </span>
        </li>
        <li class="new">
          <button type="button" @click="open(top, null)">在“{{ top.name }}”下加一个</button>
        </li>
      </ul>
    </section>

    <CategoryDialog v-model="dialogOpen" :parent="parent" :editing="editing" @saved="load" />
  </div>
</template>

<style scoped>
.categories {
  display: flex;
  flex-direction: column;
  gap: 12px;
  min-height: 300px;
}

.group {
  display: grid;
  grid-template-columns: 190px minmax(0, 1fr);
}

header {
  padding: 18px 20px;
  border-right: 1px solid var(--gj-line);
}

header h2 {
  margin-top: 8px;
  font-size: 16px;
  font-weight: 600;
}

header .acts {
  margin-top: 8px;
}

ul {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(240px, 1fr));
  gap: 0 20px;
  align-content: start;
  margin: 0;
  padding: 10px 20px;
  list-style: none;
}

li {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 56px;
  border-bottom: 1px solid var(--gj-mute);
}

.words {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
  line-height: 1.4;
}

.words strong {
  font-weight: 500;
}

.new button {
  padding: 0;
  color: var(--gj-sub);
  background: none;
  border: 0;
  cursor: pointer;
}

.new button:hover {
  color: var(--gj-ink);
  text-decoration: underline;
}
</style>
