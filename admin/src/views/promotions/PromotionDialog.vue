<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { createPromotion, updatePromotion } from '@/api/marketing'
import type { FullCutTier, OnOff, Promotion, PromotionSave, PromotionType, ScopeType } from '@/api/types'
import RateInput from '@/components/RateInput.vue'
import ScopePicker from '@/components/ScopePicker.vue'
import TimeRange from '@/components/TimeRange.vue'
import { useAction } from '@/composables/useAction'
import { dayStart, toTimeText } from '@/utils/date'
import { checkTiers, discountSentence, fullCutSentence, sortTiers } from '@/utils/rules'
import TierEditor, { type TierDraft } from './TierEditor.vue'

const props = defineProps<{ editing: Promotion | null }>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ saved: [] }>()

interface Form {
  name: string
  type: PromotionType
  scopeType: ScopeType
  scopeIds: number[]
  /** 打折和满减各存各的，来回切换类型时，填过的不会丢 */
  rate: number | null
  tiers: TierDraft[]
  startAt: string
  endAt: string
  status: OnOff
}

const emptyForm = (): Form => ({
  name: '',
  type: 'FULL_CUT',
  scopeType: 'ALL',
  scopeIds: [],
  rate: null,
  tiers: [{ full: null, cut: null }],
  startAt: toTimeText(dayStart()),
  endAt: toTimeText(dayStart(7)),
  status: 'ON',
})

function formOf(item: Promotion): Form {
  const { name, type, scopeType, scopeIds, startAt, endAt, status, rule } = item
  const form = { ...emptyForm(), name, type, scopeType, scopeIds: [...scopeIds], startAt, endAt, status }
  if (Array.isArray(rule)) form.tiers = rule.map((tier) => ({ ...tier }))
  else form.rate = rule.rate
  return form
}

const form = ref<Form>(emptyForm())
watch(visible, (open) => {
  if (open) form.value = props.editing ? formOf(props.editing) : emptyForm()
})

/** 没填的格子当 0，后面的检查会指出来 */
const tiers = computed<FullCutTier[]>(() =>
  form.value.tiers.map((tier) => ({ full: tier.full ?? 0, cut: tier.cut ?? 0 })),
)
const sentence = computed(() =>
  form.value.type === 'DISCOUNT' ? discountSentence(form.value.rate) : fullCutSentence(tiers.value),
)

const problem = computed(() => {
  const { name, type, rate, scopeType, scopeIds, startAt, endAt } = form.value
  if (!name) return '还没有起名字'
  if (type === 'DISCOUNT' && !rate) return '还没有填打几折'
  if (type === 'FULL_CUT' && checkTiers(tiers.value)) return checkTiers(tiers.value)
  if (scopeType !== 'ALL' && scopeIds.length === 0) return '还没有选对哪些商品有效'
  if (!startAt || !endAt) return '还没有选时间'
  return startAt >= endAt ? '结束时间要晚于开始时间' : ''
})

const { busy, run } = useAction()
async function submit() {
  if (problem.value) return
  const { name, type, scopeType, scopeIds, startAt, endAt, status, rate } = form.value
  const rule = type === 'DISCOUNT' ? { rate: rate ?? 100 } : sortTiers(tiers.value)
  const data: PromotionSave = { name, type, scopeType, scopeIds, startAt, endAt, status, rule }
  const ok = await run(async () => {
    await (props.editing ? updatePromotion(props.editing.id, data) : createPromotion(data))
    return '保存好了'
  })
  if (!ok) return
  visible.value = false
  emit('saved')
}
</script>

<template>
  <el-dialog v-model="visible" :title="editing ? '编辑活动' : '新增活动'" width="660" :close-on-click-modal="false">
    <el-form label-width="80px" @submit.prevent="submit">
      <el-form-item label="名字" required>
        <el-input v-model.trim="form.name" maxlength="30" placeholder="如 换季满减" />
      </el-form-item>
      <el-form-item label="类型">
        <el-radio-group v-model="form.type" :disabled="!!editing">
          <el-radio-button value="FULL_CUT">满减</el-radio-button>
          <el-radio-button value="DISCOUNT">单品打折</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item :label="form.type === 'DISCOUNT' ? '打几折' : '满减档位'" required>
        <RateInput v-if="form.type === 'DISCOUNT'" v-model="form.rate" />
        <TierEditor v-else v-model="form.tiers" />
        <p class="sentence">{{ sentence }}</p>
      </el-form-item>
      <el-form-item label="对谁有效" required>
        <ScopePicker v-model:type="form.scopeType" v-model:ids="form.scopeIds" />
      </el-form-item>
      <el-form-item label="时间" required>
        <TimeRange v-model:start="form.startAt" v-model:end="form.endAt" />
      </el-form-item>
    </el-form>
    <template #footer>
      <span class="danger small problem">{{ problem }}</span>
      <el-button @click="visible = false">取消</el-button>
      <el-button type="primary" :loading="busy" :disabled="!!problem" @click="submit">保存</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.sentence {
  width: 100%;
  margin-top: 8px;
  padding: 7px 12px;
  line-height: 1.6;
  background: var(--gj-yellow-soft);
}

.problem {
  margin-right: 14px;
}
</style>
