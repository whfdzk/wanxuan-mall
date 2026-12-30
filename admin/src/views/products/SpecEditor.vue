<script setup lang="ts">
import { Close } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { ref } from 'vue'
import { COLORS } from '@/utils/colors'
import { MAX_SPECS, type Spec } from './specMatrix'

/** 第一步：定规格名和值。改完把整份新的交出去，由外面决定收不收 */
const props = defineProps<{ specs: Spec[] }>()
const emit = defineEmits<{ change: [specs: Spec[]] }>()

const NAMES = ['颜色', '尺码', '容量', '口味', '套餐']
const inputs = ref<Record<number, string>>({})

/** 复制一份再改，不直接动传进来的数据 */
function edit(action: (copy: Spec[]) => void) {
  const copy = props.specs.map((spec) => ({ name: spec.name, values: [...spec.values] }))
  action(copy)
  emit('change', copy)
}

function addSpec() {
  const used = new Set(props.specs.map((spec) => spec.name))
  edit((copy) => copy.push({ name: NAMES.find((name) => !used.has(name)) ?? '', values: [] }))
}

function rename(index: number, name: string) {
  const text = name.trim()
  // 斜杠和逗号是后端拼接规格用的分隔符，混进来就拆不开了
  if (/[/,，]/.test(text)) {
    ElMessage.warning('规格名里不能有斜杠和逗号')
    return
  }
  edit((copy) => (copy[index].name = text))
}

function addValues(index: number, text: string) {
  // 可以一次贴好几个，用空格或逗号隔开
  const words = text.split(/[\s,，、/]+/).filter(Boolean)
  const long = words.find((word) => word.length > 10)
  if (long) {
    ElMessage.warning(`“${long}”太长了，一个值最多 10 个字`)
    return
  }
  inputs.value[index] = ''
  if (words.length === 0) return
  edit((copy) => (copy[index].values = [...new Set([...copy[index].values, ...words])]))
}

const removeValue = (index: number, value: string) =>
  edit((copy) => (copy[index].values = copy[index].values.filter((item) => item !== value)))
</script>

<template>
  <div class="spec-editor">
    <div v-for="(spec, index) in specs" :key="index" class="spec">
      <el-input
        class="name"
        :model-value="spec.name"
        maxlength="10"
        placeholder="规格名"
        :aria-label="`第 ${index + 1} 种规格的名字`"
        @change="(name: string) => rename(index, name)"
      />
      <div class="values">
        <span v-for="value in spec.values" :key="value" class="value">
          <i v-if="COLORS[value]" :style="{ background: COLORS[value] }" />
          {{ value }}
          <button type="button" :aria-label="`去掉${value}`" @click="removeValue(index, value)">
            <el-icon :size="12"><Close /></el-icon>
          </button>
        </span>
        <el-input
          v-model="inputs[index]"
          class="add"
          placeholder="写一个值，按回车"
          @keyup.enter="addValues(index, inputs[index] ?? '')"
          @blur="addValues(index, inputs[index] ?? '')"
        />
      </div>
      <el-button link type="danger" @click="edit((copy) => copy.splice(index, 1))">删掉这种规格</el-button>
      <!-- 颜色只有写成这些名字，商品图才画得出来 -->
      <div v-if="spec.name === '颜色'" class="palette">
        <button
          v-for="(hex, name) in COLORS"
          :key="name"
          type="button"
          :title="String(name)"
          :class="{ on: spec.values.includes(String(name)) }"
          :aria-label="String(name)"
          :style="{ background: hex }"
          @click="spec.values.includes(String(name)) ? removeValue(index, String(name)) : addValues(index, String(name))"
        />
        <span class="muted small">点色块加减颜色</span>
      </div>
    </div>
    <el-button v-if="specs.length < MAX_SPECS" @click="addSpec">
      {{ specs.length === 0 ? '这件商品有颜色、尺码之类的规格' : '再加一种规格' }}
    </el-button>
  </div>
</template>

<style scoped>
.spec {
  display: grid;
  grid-template-columns: 116px minmax(0, 1fr) auto;
  gap: 8px 12px;
  align-items: start;
  margin-bottom: 14px;
  padding-bottom: 14px;
  border-bottom: 1px dashed var(--gj-line);
}

.values {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.value {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 32px;
  padding: 0 6px 0 10px;
  font-size: 13px;
  background: var(--gj-bg);
  border: 1px solid var(--gj-line);
}

.value i {
  width: 12px;
  height: 12px;
  border: 1px solid rgb(29 29 31 / 20%);
  border-radius: 50%;
}

.value button {
  display: grid;
  padding: 3px;
  color: var(--gj-sub);
  background: none;
  border: 0;
  cursor: pointer;
}

.value button:hover {
  color: var(--gj-price);
}

.add {
  width: 150px;
}

.palette {
  display: flex;
  flex-wrap: wrap;
  grid-column: 2;
  gap: 7px;
  align-items: center;
}

.palette button {
  width: 20px;
  height: 20px;
  padding: 0;
  border: 1px solid rgb(29 29 31 / 22%);
  border-radius: 50%;
  cursor: pointer;
}

.palette button.on {
  outline: 2px solid var(--gj-ink);
  outline-offset: 1px;
}
</style>
