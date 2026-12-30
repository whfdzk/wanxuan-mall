<script setup lang="ts">
import { Close } from '@element-plus/icons-vue'
import { computed, ref, watch } from 'vue'
import { createSynonym, updateSynonym } from '@/api/search'
import type { Synonym } from '@/api/types'
import { useAction } from '@/composables/useAction'

const props = defineProps<{ editing: Synonym | null }>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ saved: [] }>()

const words = ref<string[]>([])
const input = ref('')
watch(visible, (open) => {
  if (!open) return
  words.value = [...(props.editing?.words ?? [])]
  input.value = ''
})

function add() {
  // 可以一次贴好几个，用空格或逗号隔开；重复的自动去掉
  const more = input.value.split(/[\s,，、]+/).filter(Boolean)
  words.value = [...new Set([...words.value, ...more])]
  input.value = ''
}
const remove = (word: string) => (words.value = words.value.filter((item) => item !== word))
/** 第一个是标准叫法，点别的词可以把它提到最前面 */
const first = (word: string) => (words.value = [word, ...words.value.filter((item) => item !== word)])

const tooLong = computed(() => words.value.join(',').length > 200)

const { busy, run } = useAction()
async function submit() {
  add()
  if (words.value.length < 2 || tooLong.value) return
  const ok = await run(async () => {
    await (props.editing ? updateSynonym(props.editing.id, words.value) : createSynonym(words.value))
    return '保存好了，已经生效'
  })
  if (!ok) return
  visible.value = false
  emit('saved')
}
</script>

<template>
  <el-dialog v-model="visible" :title="editing ? '编辑同义词' : '新增同义词'" width="500">
    <div class="words">
      <span v-for="(word, index) in words" :key="word" class="word" :class="{ standard: index === 0 }">
        <button type="button" class="text" :title="index === 0 ? '标准叫法' : '设成标准叫法'" @click="first(word)">
          {{ word }}
        </button>
        <button type="button" class="close" :aria-label="`去掉${word}`" @click="remove(word)">
          <el-icon :size="12"><Close /></el-icon>
        </button>
      </span>
      <span v-if="!words.length" class="muted">还没有词</span>
    </div>
    <el-input v-model="input" maxlength="100" placeholder="写一个词按回车，也可以一次写几个，用逗号隔开" @keydown.enter.prevent="add">
      <template #append><el-button @click="add">加进去</el-button></template>
    </el-input>
    <p class="field-hint">黄色的是标准叫法，点别的词可以换。写进来的词，搜的时候都当成一个意思。</p>
    <p v-if="tooLong" class="danger small">这组词太多了，拆成两组吧</p>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="busy" :disabled="tooLong || (words.length < 2 && !input.trim())" @click="submit">
        保存
      </el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.words {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  min-height: 34px;
  margin-bottom: 14px;
}

.word {
  display: inline-flex;
  align-items: center;
  background: var(--gj-bg);
  border: 1px solid var(--gj-line);
}

.standard {
  font-weight: 600;
  background: var(--gj-yellow);
  border-color: var(--gj-yellow);
}

.word button {
  height: 30px;
  color: inherit;
  font-size: 13px;
  font-weight: inherit;
  background: none;
  border: 0;
  cursor: pointer;
}

.text {
  padding: 0 2px 0 10px;
}

.close {
  display: grid;
  place-items: center;
  padding: 0 7px;
}
</style>
