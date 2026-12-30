<script setup lang="ts">
import YuanInput from '@/components/YuanInput.vue'

/** 还没填的格子是 null，保存前会检查 */
export interface TierDraft {
  full: number | null
  cut: number | null
}

const tiers = defineModel<TierDraft[]>({ required: true })

const add = () => (tiers.value = [...tiers.value, { full: null, cut: null }])
const remove = (index: number) => (tiers.value = tiers.value.filter((_, at) => at !== index))
</script>

<template>
  <div class="tier-editor">
    <div v-for="(tier, index) in tiers" :key="index" class="tier">
      <span>满</span>
      <YuanInput v-model="tier.full" placeholder="门槛" :label="`第 ${index + 1} 档满多少`" />
      <span>减</span>
      <YuanInput v-model="tier.cut" placeholder="优惠" :label="`第 ${index + 1} 档减多少`" />
      <el-button v-if="tiers.length > 1" link type="danger" @click="remove(index)">删掉</el-button>
    </div>
    <el-button v-if="tiers.length < 5" link type="primary" @click="add">再加一档</el-button>
  </div>
</template>

<style scoped>
.tier {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
</style>
