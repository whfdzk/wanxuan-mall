<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { deleteSynonym, fetchSynonyms } from '@/api/search'
import type { Synonym } from '@/api/types'
import EmptyHint from '@/components/EmptyHint.vue'
import { confirmDanger, useAction } from '@/composables/useAction'
import { useLoader } from '@/composables/useLoader'
import SynonymDialog from './SynonymDialog.vue'

const emit = defineEmits<{ changed: [] }>()

const { data, loading, error, load } = useLoader(fetchSynonyms)
onMounted(load)

const keyword = ref('')
const groups = computed(() =>
  (data.value ?? []).filter((group) => !keyword.value || group.words.some((word) => word.includes(keyword.value))),
)

const dialogOpen = ref(false)
const editing = ref<Synonym | null>(null)
function open(group: Synonym | null) {
  editing.value = group
  dialogOpen.value = true
}

function changed() {
  void load()
  emit('changed')
}

const { run } = useAction()
async function remove(group: Synonym) {
  const message = `删掉后，搜“${group.words[1] ?? group.words[0]}”就找不到只写了“${group.words[0]}”的商品了。`
  if (!(await confirmDanger('删除这组词', message, '删除'))) return
  const ok = await run(async () => {
    await deleteSynonym(group.id)
    return '已删除'
  })
  if (ok) changed()
}
</script>

<template>
  <section class="sheet">
    <div class="sheet-head">
      <h2>同义词</h2>
      <span class="muted small">搜其中一个，其他的也一起搜。改完马上生效</span>
      <span class="spacer" />
      <el-input v-model.trim="keyword" size="small" clearable placeholder="找词" style="width: 110px" />
      <el-button type="primary" size="small" @click="open(null)">新增一组</el-button>
    </div>
    <div v-loading="loading && !data" class="synonym-body">
      <EmptyHint v-if="error && !data" error title="同义词没有加载出来" :detail="error" @retry="load" />
      <EmptyHint v-else-if="data && !groups.length" :title="keyword ? '没有这个词' : '还没有同义词'" />
      <ul v-else>
        <li v-for="group in groups" :key="group.id">
          <span class="gj-tag standard">{{ group.words[0] }}</span>
          <span class="others">{{ group.words.slice(1).join('，') }}</span>
          <el-button link type="primary" size="small" @click="open(group)">编辑</el-button>
          <el-button link type="danger" size="small" @click="remove(group)">删除</el-button>
        </li>
      </ul>
    </div>
    <SynonymDialog v-model="dialogOpen" :editing="editing" @saved="changed" />
  </section>
</template>

<style scoped>
.synonym-body {
  min-height: 160px;
  max-height: 560px;
  overflow-y: auto;
}

ul {
  margin: 0;
  padding: 0 20px 14px;
  list-style: none;
}

li {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 9px 0;
  border-bottom: 1px solid var(--gj-mute);
}

li .el-button + .el-button {
  margin-left: 0;
}

.standard {
  font-size: 13px;
  font-weight: 600;
  background: var(--gj-yellow);
}

.others {
  flex: 1;
  color: var(--gj-sub);
}
</style>
