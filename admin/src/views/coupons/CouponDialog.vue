<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { createCoupon, updateCoupon } from '@/api/marketing'
import type { Coupon, CouponSave, CouponType, OnOff, ScopeType } from '@/api/types'
import RateInput from '@/components/RateInput.vue'
import ScopePicker from '@/components/ScopePicker.vue'
import TimeRange from '@/components/TimeRange.vue'
import YuanInput from '@/components/YuanInput.vue'
import { useAction } from '@/composables/useAction'
import { dayStart, toTimeText } from '@/utils/date'
import { checkCoupon, couponSentence } from '@/utils/rules'

const props = defineProps<{ editing: Coupon | null }>()
const visible = defineModel<boolean>({ required: true })
const emit = defineEmits<{ saved: [] }>()

interface Form {
  name: string
  type: CouponType
  threshold: number | null
  cut: number | null
  rate: number | null
  maxCut: number | null
  scopeType: ScopeType
  scopeIds: number[]
  total: number
  perUser: number
  startAt: string
  endAt: string
  status: OnOff
}

const emptyForm = (): Form => ({
  name: '',
  type: 'CUT',
  threshold: null,
  cut: null,
  rate: null,
  maxCut: null,
  scopeType: 'ALL',
  scopeIds: [],
  total: 1000,
  perUser: 1,
  startAt: toTimeText(dayStart()),
  endAt: toTimeText(dayStart(7)),
  status: 'ON',
})

function formOf(item: Coupon): Form {
  const { name, type, scopeType, scopeIds, total, perUser, startAt, endAt, status } = item
  const same = { name, type, scopeType, scopeIds: [...scopeIds], total, perUser, startAt, endAt, status }
  // 后端用 0 表示“没有这个限制”，输入框里空着更清楚
  return {
    ...same,
    threshold: item.threshold || null,
    cut: item.cut || null,
    rate: type === 'RATE' ? item.rate : null,
    maxCut: item.maxCut || null,
  }
}

const form = ref<Form>(emptyForm())
watch(visible, (open) => {
  if (open) form.value = props.editing ? formOf(props.editing) : emptyForm()
})

/** 只要有一个人领了，规则就锁住：领的时候说好满 200 减 20，不能事后变成减 10 */
const claimed = computed(() => props.editing?.claimed ?? 0)
const locked = computed(() => claimed.value > 0)
const sentence = computed(() => couponSentence(form.value))

const problem = computed(() => {
  const { name, scopeType, scopeIds, startAt, endAt, total } = form.value
  if (!name) return '还没有起名字'
  if (checkCoupon(form.value)) return checkCoupon(form.value)
  if (scopeType !== 'ALL' && scopeIds.length === 0) return '还没有选对哪些商品有效'
  if (total < claimed.value) return `已经领走 ${claimed.value} 张，总数不能比它少`
  if (!startAt || !endAt) return '还没有选时间'
  if (locked.value && props.editing && endAt < props.editing.endAt) return '已经有人领了，结束时间只能往后延'
  return startAt >= endAt ? '结束时间要晚于开始时间' : ''
})

const { busy, run } = useAction()
async function submit() {
  if (problem.value) return
  const { type, threshold, cut, rate, maxCut } = form.value
  const data: CouponSave = {
    ...form.value,
    threshold: threshold ?? 0,
    cut: type === 'CUT' ? (cut ?? 0) : 0,
    rate: type === 'RATE' ? (rate ?? 100) : 100,
    maxCut: type === 'RATE' ? (maxCut ?? 0) : 0,
  }
  const ok = await run(async () => {
    await (props.editing ? updateCoupon(props.editing.id, data) : createCoupon(data))
    return '保存好了'
  })
  if (!ok) return
  visible.value = false
  emit('saved')
}
</script>

<template>
  <el-dialog v-model="visible" :title="editing ? '编辑优惠券' : '新增优惠券'" width="660" :close-on-click-modal="false">
    <el-alert
      v-if="locked"
      class="lock"
      type="warning"
      :closable="false"
      :title="`已经有 ${claimed} 张被领走，规则锁住了，只能改名字、总数和结束时间`"
    />
    <el-form label-width="80px" @submit.prevent="submit">
      <el-form-item label="名字" required>
        <el-input v-model.trim="form.name" maxlength="30" placeholder="如 新人见面礼" />
      </el-form-item>
      <el-form-item label="类型">
        <el-radio-group v-model="form.type" :disabled="!!editing">
          <el-radio-button value="CUT">减钱</el-radio-button>
          <el-radio-button value="RATE">打折</el-radio-button>
        </el-radio-group>
      </el-form-item>
      <el-form-item label="规则" required>
        <div class="rule">
          <span>满</span>
          <YuanInput v-model="form.threshold" :disabled="locked" placeholder="不限" label="满多少能用" />
          <template v-if="form.type === 'CUT'">
            <span>减</span>
            <YuanInput v-model="form.cut" :disabled="locked" placeholder="多少" label="减多少" />
          </template>
          <template v-else>
            <span>打</span>
            <RateInput v-model="form.rate" :disabled="locked" />
            <span>最多减</span>
            <YuanInput v-model="form.maxCut" class="cap" :disabled="locked" placeholder="不封顶" label="最多减多少" />
          </template>
        </div>
        <p class="sentence">{{ sentence }}</p>
      </el-form-item>
      <el-form-item label="对谁有效" required>
        <ScopePicker v-model:type="form.scopeType" v-model:ids="form.scopeIds" :disabled="locked" />
      </el-form-item>
      <el-form-item label="发多少张">
        <el-input-number v-model="form.total" :min="1" :max="1000000" :precision="0" />
        <span class="per">每人最多领</span>
        <el-input-number v-model="form.perUser" :min="1" :max="99" :precision="0" :disabled="locked" />
      </el-form-item>
      <el-form-item label="时间" required>
        <TimeRange v-model:start="form.startAt" v-model:end="form.endAt" :lock-start="locked" />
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
.lock {
  margin-bottom: 16px;
}

.rule {
  display: flex;
  align-items: center;
  gap: 8px;
}

.cap {
  width: 104px;
}

.sentence {
  width: 100%;
  margin-top: 8px;
  padding: 7px 12px;
  line-height: 1.6;
  background: var(--gj-yellow-soft);
}

.per {
  margin: 0 10px 0 20px;
}

.problem {
  margin-right: 14px;
}
</style>
