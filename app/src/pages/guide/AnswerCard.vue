<script setup lang="ts">
import { computed } from 'vue'
import LineIcon from '@/components/LineIcon.vue'
import PriceTag from '@/components/PriceTag.vue'
import ProductArt from '@/components/ProductArt.vue'
import type { GuideAnswer } from '@/types/ai'
import { yuan } from '@/utils/money'
import { go } from '@/utils/nav'

/** 导购的一次回答：听懂了什么、一句话回复、找到的商品 */
const props = defineProps<{ answer: GuideAnswer }>()

/** 把听出来的条件列出来，听错了用户一眼就能发现 */
const heard = computed(() => {
  const i = props.answer.intent
  const list = [i.scene, i.category || i.keyword, i.color]
  if (i.priceMin != null && i.priceMax != null) list.push(`${yuan(i.priceMin)}–${yuan(i.priceMax)} 元`)
  else if (i.priceMax != null) list.push(`${yuan(i.priceMax)} 元以内`)
  else if (i.priceMin != null) list.push(`${yuan(i.priceMin)} 元以上`)
  return list.filter((x): x is string => !!x)
})

function searchMore() {
  const i = props.answer.intent
  go('/pages/result/index', { q: [i.color, i.keyword || i.category].filter(Boolean).join('') })
}
</script>

<template>
  <view class="card">
    <view v-if="heard.length" class="heard small"><text class="muted">我听到的：</text><text v-for="h in heard" :key="h" class="heard-one">{{ h }}</text></view>
    <view class="reply">{{ answer.reply }}</view>

    <view v-for="p in answer.products" :key="p.id" class="pick" role="button" @click="go('/pages/product/index', { id: p.id, skuId: p.skuId })">
      <view class="pick-pic"><ProductArt :art="p.art" :color="p.color" :id="p.id" /></view>
      <view class="pick-info">
        <view class="pick-title one-line">{{ p.title }}</view>
        <view class="small two-lines">{{ p.reason }}</view>
        <view class="between"><PriceTag :price="p.price" :origin="p.originPrice" size="s" /><text class="muted tiny">{{ p.stock > 0 ? `库存 ${p.stock}` : '没货了' }}</text></view>
      </view>
    </view>
    <view v-if="heard.length" class="link more" role="button" @click="searchMore">自己去搜索结果里挑<LineIcon name="next" :size="13" /></view>
  </view>
</template>

<style scoped>
.heard {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  margin-bottom: 8px;
}

.heard-one {
  padding: 1px 7px;
  background: var(--yellow-pale);
  border-radius: 3px;
}

.reply {
  white-space: pre-wrap;
}

.pick {
  display: flex;
  gap: 10px;
  padding-top: 12px;
  margin-top: 12px;
  border-top: 1px solid var(--line);
  cursor: pointer;
}

.pick-pic {
  flex: none;
  width: 84px;
}

.pick-info {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 4px;
  min-width: 0;
}

.pick-title {
  font-size: 14px;
  font-weight: 600;
}

.more {
  margin-top: 12px;
}
</style>
