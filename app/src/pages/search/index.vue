<script setup lang="ts">
import { ref, watch } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { fetchSuggest } from '@/api/product'
import LineIcon from '@/components/LineIcon.vue'
import { useHistoryStore } from '@/stores/history'
import { back, go, queryText, replace } from '@/utils/nav'
import { confirmBox, toast } from '@/utils/ui'

const history = useHistoryStore()
const text = ref('')
const suggests = ref<string[]>([])

// 新手不知道搜什么，给几个能看出搜索本事的例子
const EXAMPLES = ['红色连衣裙', '蓝牙耳机', '送长辈的保温杯', '白色运动鞋', '夏天穿的T恤', '露营帐篷']

let timer: ReturnType<typeof setTimeout> | undefined

// 边打字边联想：停手 200 毫秒才去问，不然打一个“连衣裙”要发三次请求
watch(text, (value) => {
  clearTimeout(timer)
  const word = value.trim()
  if (!word) {
    suggests.value = []
    return
  }
  timer = setTimeout(async () => {
    try {
      const list = await fetchSuggest(word)
      // 等结果的时候又接着打字了，这份就过期了
      if (word === text.value.trim()) suggests.value = list
    } catch {
      // 联想只是帮忙，取不到就不显示，不打扰用户
      suggests.value = []
    }
  }, 200)
})

/** 从结果页点进来改词时，用替换，免得搜几次就要按几次返回 */
let fromResult = false
onLoad((query) => {
  text.value = queryText(query?.q)
  fromResult = !!query?.from
})

function run(word: string) {
  const q = word.trim()
  if (!q) {
    toast('先写点什么再搜')
    return
  }
  history.add(q)
  if (fromResult) replace('/pages/result/index', { q })
  else go('/pages/result/index', { q })
}

async function clearHistory() {
  if (await confirmBox('清空搜索历史', '清掉以后找不回来。', '清空')) history.clear()
}
</script>

<template>
  <view>
    <view class="find-bar">
      <view class="find-back" role="button" aria-label="返回" @click="back()"><LineIcon name="back" :size="22" /></view>
      <view class="find-input">
        <input v-model="text" class="grow" focus maxlength="40" placeholder="想买什么" confirm-type="search" @confirm="run(text)" />
        <view v-if="text" class="find-clear" role="button" aria-label="清空" @click="text = ''"><LineIcon name="close" :size="15" /></view>
      </view>
      <text class="find-go" role="button" @click="run(text)">搜索</text>
    </view>

    <view v-if="text.trim() && suggests.length" class="suggests">
      <view v-for="s in suggests" :key="s" class="suggest" role="button" @click="run(s)">
        <LineIcon name="search" :size="16" class="muted" /><text>{{ s }}</text>
      </view>
    </view>

    <view v-else class="wrap">
      <view v-if="history.words.length" class="part">
        <view class="between part-head">
          <text class="marker">搜过的</text>
          <view class="link" role="button" @click="clearHistory"><LineIcon name="trash" :size="15" />清空</view>
        </view>
        <view class="chips">
          <view v-for="w in history.words" :key="w" class="chip" role="button" @click="run(w)">{{ w }}</view>
        </view>
      </view>
      <view class="part">
        <view class="part-head"><text class="marker">试试这些</text></view>
        <view class="chips">
          <view v-for="w in EXAMPLES" :key="w" class="chip" role="button" @click="run(w)">{{ w }}</view>
        </view>
      </view>
    </view>
  </view>
</template>

<style scoped>
.find-bar {
  position: sticky;
  top: 0;
  z-index: 10;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  background: var(--bg);
}

.find-back {
  padding: 8px 0;
  cursor: pointer;
}

.find-input {
  display: flex;
  flex: 1;
  align-items: center;
  height: 42px;
  padding: 0 6px 0 12px;
  background: var(--card);
  border: 2px solid var(--ink);
  border-radius: 6px;
}

.find-clear {
  padding: 8px;
  color: var(--sub);
  cursor: pointer;
}

.find-go {
  padding: 0 14px;
  background: var(--yellow);
  border-radius: 5px;
  font-weight: 700;
  line-height: 42px;
  cursor: pointer;
}

.suggests {
  background: var(--card);
}

.suggest {
  display: flex;
  align-items: center;
  gap: 10px;
  height: 48px;
  margin: 0 14px;
  border-bottom: 1px solid var(--line);
  cursor: pointer;
}

.part {
  margin-bottom: 24px;
}

.part-head {
  margin-bottom: 12px;
}
</style>
