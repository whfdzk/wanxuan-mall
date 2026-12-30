<script setup lang="ts">
import { Search } from '@element-plus/icons-vue'
import { computed, ref, watch } from 'vue'
import { trySearch } from '@/api/search'
import EmptyHint from '@/components/EmptyHint.vue'
import GoodsCell from '@/components/GoodsCell.vue'
import PriceTag from '@/components/PriceTag.vue'
import { useLoader } from '@/composables/useLoader'
import { COLORS } from '@/utils/colors'
import { count } from '@/utils/format'
import FacetList from './FacetList.vue'

const props = defineProps<{ changes: number }>()

const input = ref('')
/** 已经搜过的词。和输入框分开，边打字边改时下面的结果不会对不上号 */
const searched = ref('')
const { data, loading, error, load } = useLoader(trySearch)

const EXAMPLES = ['红色连衣裙', '跑步鞋', '送长辈的保温杯']

function start(word = input.value) {
  input.value = word
  searched.value = word.trim()
  if (searched.value) void load(searched.value)
}
watch(
  () => props.changes,
  () => {
    if (searched.value) void load(searched.value)
  },
)

const facets = computed(() => {
  const found = data.value?.facets
  if (!found) return []
  return [
    { title: '类目', items: found.categories.map(({ name, count: size }) => ({ name, count: size })) },
    { title: '品牌', items: found.brands },
    { title: '颜色', items: found.colors.map((item) => ({ ...item, dot: COLORS[item.name] })) },
    { title: '价格', items: found.prices.map((item) => ({ name: item.label, count: item.count })) },
  ].filter((group) => group.items.length > 0)
})
</script>

<template>
  <section class="sheet try-search">
    <div class="sheet-head">
      <h2>试着搜一下</h2>
      <span class="muted small">和用户搜到的一样</span>
    </div>
    <div class="box">
      <el-input
        v-model="input"
        size="large"
        clearable
        :prefix-icon="Search"
        placeholder="用户会怎么搜，就怎么写"
        @keyup.enter="start()"
      />
      <el-button type="primary" size="large" :loading="loading" @click="start()">搜</el-button>
    </div>

    <EmptyHint v-if="!searched" title="写个词，看它被拆成什么" detail="也可以点下面的例子">
      <el-button v-for="word in EXAMPLES" :key="word" size="small" @click="start(word)">{{ word }}</el-button>
    </EmptyHint>
    <EmptyHint v-else-if="error" error title="没有搜成" :detail="error" @retry="start()" />

    <div v-else-if="data" class="result">
      <p class="sum">
        找到 <strong class="num">{{ count(data.total) }}</strong> 件，用了
        <strong class="num">{{ data.costMs }}</strong> 毫秒，第 {{ data.version }} 版搜索
      </p>

      <template v-if="data.version === 3">
        <h3>拆成了这些词</h3>
        <ul class="words">
          <li v-for="word in data.words" :key="word">
            <span class="gj-tag word">{{ word }}</span>
            <template v-for="more in data.expanded.filter((item) => item.word === word)" :key="more.word">
              <span class="muted small">还会一起搜</span>
              <span v-for="to in more.to" :key="to" class="to">{{ to }}</span>
            </template>
          </li>
          <li v-if="!data.words.length" class="muted">没有拆出词</li>
        </ul>
        <h3>筛选栏上的数字</h3>
        <FacetList v-for="group in facets" :key="group.title" :title="group.title" :items="group.items" />
      </template>
      <p v-else class="muted old">前两版不拆词给人看，也没有筛选计数。到“版本”里换成第三版就能看到</p>

      <h3>排在最前面的</h3>
      <EmptyHint v-if="!data.items.length" title="一件也没搜到" detail="看看是不是少一组同义词" />
      <ol v-else>
        <li v-for="item in data.items" :key="`${item.id}-${item.skuId}`">
          <GoodsCell
            class="goods"
            :art="item.art"
            :color="item.color"
            :title="item.title"
            :sub="`${item.brand}，卖出 ${count(item.sales)}，${item.score} 分`"
            :seed="item.id"
            :size="36"
          />
          <PriceTag :fen="item.price" plain />
        </li>
      </ol>
    </div>
  </section>
</template>

<style scoped>
.box {
  display: flex;
  gap: 10px;
  padding: 4px 20px 16px;
}

.result {
  padding: 0 20px 20px;
}

.sum {
  padding: 10px 14px;
  background: var(--gj-yellow-soft);
}

h3 {
  margin: 20px 0 8px;
  font-size: 13px;
  font-weight: 600;
}

.words,
ol {
  margin: 0;
  padding: 0;
  list-style: none;
}

.words li {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  padding: 4px 0;
}

.word {
  font-weight: 600;
  background: var(--gj-yellow);
}

.to {
  padding: 0 8px;
  font-size: 13px;
  line-height: 22px;
  border: 1px dashed #b5b4ac;
}

.old {
  margin-top: 14px;
}

ol li {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 8px 0;
  border-bottom: 1px solid var(--gj-mute);
}

.goods {
  flex: 1;
}
</style>
