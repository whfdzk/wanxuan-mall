<script setup lang="ts">
import type { Attr } from '@/api/types'

/** 属性只给人看，比如材质、产地，不影响价格和库存。影响价格的要做成规格 */
const attrs = defineModel<Attr[]>({ required: true })

const add = () => (attrs.value = [...attrs.value, { name: '', value: '' }])
const remove = (index: number) => (attrs.value = attrs.value.filter((_, at) => at !== index))
</script>

<template>
  <div class="attrs-editor">
    <div v-for="(attr, index) in attrs" :key="index" class="attr">
      <el-input v-model.trim="attr.name" maxlength="10" placeholder="属性名，如 材质" />
      <el-input v-model.trim="attr.value" maxlength="30" placeholder="属性值，如 棉" />
      <el-button link type="danger" @click="remove(index)">删掉</el-button>
    </div>
    <el-button v-if="attrs.length < 8" link type="primary" @click="add">加一条属性</el-button>
  </div>
</template>

<style scoped>
.attrs-editor {
  width: 100%;
}

.attr {
  display: grid;
  grid-template-columns: 160px 1fr auto;
  gap: 10px;
  margin-bottom: 8px;
}
</style>
