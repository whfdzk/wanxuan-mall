<script setup lang="ts">
import { computed, reactive, watch } from 'vue'
import { createCategory, updateCategory } from '@/api/categories'
import type { Category } from '@/api/types'
import ProductArt from '@/components/ProductArt.vue'
import { useAction } from '@/composables/useAction'
import { ARTS } from '@/utils/art'

/** parent 是空的就是一级类目；editing 是空的就是新增 */
const props = defineProps<{ parent: Category | null; editing: Category | null }>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ saved: [] }>()

const form = reactive({ name: '', art: 'box', sort: 0 })
watch(visible, (open) => {
  if (!open) return
  form.name = props.editing?.name ?? ''
  form.art = props.editing?.art ?? props.parent?.art ?? 'box'
  form.sort = props.editing?.sort ?? 0
})

const title = computed(() => {
  if (props.editing) return `编辑“${props.editing.name}”`
  return props.parent ? `在“${props.parent.name}”下加类目` : '新增一级类目'
})

const { busy, run } = useAction()
async function submit() {
  if (!form.name) return
  const ok = await run(async () => {
    const data = { ...form, parentId: props.parent?.id ?? 0 }
    await (props.editing ? updateCategory(props.editing.id, data) : createCategory(data))
    return '保存好了'
  })
  if (!ok) return
  visible.value = false
  emit('saved')
}
</script>

<template>
  <el-dialog v-model="visible" :title="title" width="440">
    <el-form label-width="64px" @submit.prevent="submit">
      <el-form-item label="名字" required>
        <el-input v-model.trim="form.name" maxlength="20" autofocus />
      </el-form-item>
      <el-form-item label="图案">
        <div class="art">
          <el-select v-model="form.art" filterable>
            <el-option v-for="(item, code) in ARTS" :key="code" :value="code" :label="item.name" />
          </el-select>
          <ProductArt :art="form.art" :seed="editing?.id ?? 0" :size="48" />
        </div>
        <p class="field-hint">这个类目下的商品图都按它来画</p>
      </el-form-item>
      <el-form-item label="排序">
        <el-input-number v-model="form.sort" :min="0" :max="9999" :precision="0" />
        <p class="field-hint">小的排前面</p>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="busy" :disabled="!form.name" @click="submit">保存</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.art {
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
}
</style>
