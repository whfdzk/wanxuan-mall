<script setup lang="ts">
import { nextTick, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { askGuide, fetchAiStatus } from '@/api/ai'
import AppButton from '@/components/AppButton.vue'
import DemoBadge from '@/components/DemoBadge.vue'
import NavHead from '@/components/NavHead.vue'
import type { AiMode, GuideAnswer } from '@/types/ai'
import { queryText } from '@/utils/nav'
import { errorText } from '@/utils/ui'
import AnswerCard from './AnswerCard.vue'

interface Turn {
  id: number
  question: string
  answer: GuideAnswer | null
  error: string
}

const EXAMPLES = ['200 元以内的红色连衣裙', '送爸爸的保温杯，要耐看', '周末露营要带什么', '宿舍用的小台灯，便宜点']

const mode = ref<AiMode>()
const text = ref('')
const busy = ref(false)
const turns = ref<Turn[]>([])

async function run(turn: Turn) {
  busy.value = true
  turn.error = ''
  scrollToEnd()
  try {
    turn.answer = await askGuide(turn.question)
    mode.value = turn.answer.mode
  } catch (err) {
    turn.error = errorText(err)
  } finally {
    busy.value = false
    scrollToEnd()
  }
}

function ask(question: string) {
  const content = question.trim()
  if (!content || busy.value) return
  text.value = ''
  turns.value.push({ id: Date.now(), question: content, answer: null, error: '' })
  // 从数组里再取出来的才是响应式的，改它页面才会跟着变
  run(turns.value[turns.value.length - 1])
}

/** 滚到最后一问的开头，而不是最底下：商品多的时候，用户要先看到回答 */
async function scrollToEnd() {
  await nextTick()
  // 定位时要给顶部的标题栏留出高度，见样式里的 scroll-margin-top
  // （document 只有网页里才有，这个项目只跑 H5，可以直接用）
  document.querySelector('.turn:last-child')?.scrollIntoView()
}

onLoad(async (query) => {
  text.value = queryText(query?.text)
  try {
    mode.value = (await fetchAiStatus()).mode
  } catch {
    // 状态取不到不影响提问，回答里也会带上
  }
})
</script>

<template>
  <view>
    <NavHead title="AI 导购"><template #right><DemoBadge :mode="mode" /></template></NavHead>
    <view class="wrap with-bar">
      <view class="hello">
        <view class="strong">想买什么，直接说。</view>
        <view class="muted small">我只帮你找，不会替你加购物车，更不会替你下单。价格和库存都是现查的。</view>
        <view class="chips examples">
          <view v-for="e in EXAMPLES" :key="e" class="chip" role="button" @click="ask(e)">{{ e }}</view>
        </view>
      </view>

      <view v-for="t in turns" :key="t.id" class="turn">
        <view class="ask-text">{{ t.question }}</view>
        <AnswerCard v-if="t.answer" :answer="t.answer" />
        <view v-else-if="t.error" class="card between"><text class="small grow">{{ t.error }}</text><AppButton kind="plain" small :disabled="busy" @press="run(t)">再问一次</AppButton></view>
        <view v-else class="card"><view class="muted small">正在货架上找…</view><view class="bone think" /><view class="bone think short" /></view>
      </view>
    </view>

    <view class="bottom-bar">
      <input v-model="text" class="grow ask-input" maxlength="100" placeholder="比如：300 元以内的蓝牙耳机" confirm-type="send" @confirm="ask(text)" />
      <AppButton :busy="busy" busy-text="在找…" :disabled="!text.trim()" @press="ask(text)">问</AppButton>
    </view>
  </view>
</template>

<style scoped>
.hello {
  padding: 6px 2px 18px;
}

.examples {
  margin-top: 12px;
}

.turn {
  margin-bottom: 18px;
  scroll-margin-top: 58px;
}

.ask-text {
  width: fit-content;
  max-width: 84%;
  margin: 0 0 10px auto;
  padding: 9px 13px;
  background: var(--ink);
  border-radius: 6px 6px 0 6px;
  color: #fff;
}

.think {
  height: 13px;
  margin-top: 10px;
}

.think.short {
  width: 60%;
}

.ask-input {
  height: 46px;
  padding: 0 12px;
  background: var(--bg);
  border: 1.5px solid var(--ink);
  border-radius: 5px;
}
</style>
