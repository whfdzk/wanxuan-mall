<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import AppButton from '@/components/AppButton.vue'
import { COLOR_HEX } from '@/components/art/paint'
import type { Facets, NameCount, PriceRange, SearchFilter } from '@/types/search'
import { toast } from '@/utils/ui'

// 从右边拉出来的筛选。点一下马上重新找，数量跟着变，
// 用户不用关掉面板就知道这么选还剩几件。
const props = defineProps<{ show: boolean; facets: Facets | null; filter: SearchFilter; total: number; loading: boolean }>()
const emit = defineEmits<{ change: [change: Partial<SearchFilter>]; clear: []; close: [] }>()

/** 选上的条件后端可能不再返回（比如数量是 0），补回来，否则没法取消 */
function withChosen(list: NameCount[] | undefined, chosen: string[]): NameCount[] {
  const all = list ?? []
  const missing = chosen.filter((name) => !all.some((x) => x.name === name)).map((name) => ({ name, count: 0 }))
  return [...missing, ...all]
}

const brands = computed(() => withChosen(props.facets?.brands, props.filter.brands).slice(0, 24))
const colors = computed(() => withChosen(props.facets?.colors, props.filter.colors))
const noFacets = computed(() => !props.facets?.categories.length && !props.facets?.brands.length)

const toggle = (list: string[], name: string) => (list.includes(name) ? list.filter((x) => x !== name) : [...list, name])

const samePrice = (p: PriceRange) => (props.filter.priceMin ?? 0) === p.min && props.filter.priceMax === p.max && hasPrice.value
const hasPrice = computed(() => props.filter.priceMin !== null || props.filter.priceMax !== null)

function choosePrice(p: PriceRange) {
  emit('change', samePrice(p) ? { priceMin: null, priceMax: null } : { priceMin: p.min, priceMax: p.max })
}

// 自己填价格，单位是元；外面条件变了要跟着变
const minText = ref('')
const maxText = ref('')
watch(
  () => [props.show, props.filter.priceMin, props.filter.priceMax],
  () => {
    minText.value = props.filter.priceMin ? String(props.filter.priceMin / 100) : ''
    maxText.value = props.filter.priceMax ? String(props.filter.priceMax / 100) : ''
  },
)

function applyPrice() {
  const toFen = (text: string) => (Number(text) > 0 ? Math.round(Number(text) * 100) : null)
  const [min, max] = [toFen(minText.value), toFen(maxText.value)]
  if (min !== null && max !== null && min > max) toast('最低价比最高价还高，检查一下')
  else emit('change', { priceMin: min, priceMax: max })
}
</script>

<template>
  <view v-if="show" class="drawer-mask" @click="emit('close')">
    <view class="drawer" @click.stop>
      <view class="drawer-body">
        <view v-if="noFacets" class="muted small">现在用的是前两版搜索，算不出每个条件各有几件，只能按价格筛。</view>

        <template v-if="facets?.categories.length">
          <view class="drawer-title">类目</view>
          <view class="chips">
            <view
              v-for="c in facets.categories"
              :key="c.id"
              class="chip"
              :class="{ on: filter.categoryId === c.id }"
              role="button"
              @click="emit('change', { categoryId: filter.categoryId === c.id ? null : c.id })"
            >{{ c.name }}<text class="num">{{ c.count }}</text></view>
          </view>
        </template>

        <template v-if="colors.length">
          <view class="drawer-title">颜色</view>
          <view class="chips">
            <view v-for="c in colors" :key="c.name" class="chip" :class="{ on: filter.colors.includes(c.name) }" role="button" @click="emit('change', { colors: toggle(filter.colors, c.name) })">
              <view class="swatch" :style="{ background: COLOR_HEX[c.name] }" />{{ c.name }}<text class="num">{{ c.count }}</text>
            </view>
          </view>
        </template>

        <view class="drawer-title">价格</view>
        <view class="chips">
          <view v-for="p in facets?.prices" :key="p.label" class="chip" :class="{ on: samePrice(p) }" role="button" @click="choosePrice(p)">
            {{ p.label }}<text class="num">{{ p.count }}</text>
          </view>
        </view>
        <view class="price-form">
          <input v-model="minText" class="price-input" type="digit" maxlength="7" placeholder="最低价" />
          <text class="muted">到</text>
          <input v-model="maxText" class="price-input" type="digit" maxlength="7" placeholder="最高价" />
          <AppButton kind="plain" small @press="applyPrice">按这个找</AppButton>
        </view>

        <template v-if="brands.length">
          <view class="drawer-title">品牌</view>
          <view class="chips">
            <view v-for="b in brands" :key="b.name" class="chip" :class="{ on: filter.brands.includes(b.name) }" role="button" @click="emit('change', { brands: toggle(filter.brands, b.name) })">
              {{ b.name }}<text class="num">{{ b.count }}</text>
            </view>
          </view>
        </template>
      </view>
      <view class="drawer-foot">
        <AppButton kind="plain" @press="emit('clear')">清空</AppButton>
        <AppButton class="grow" @press="emit('close')">{{ loading ? '正在找…' : `看这 ${total} 件` }}</AppButton>
      </view>
    </view>
  </view>
</template>

<style scoped>
.drawer-mask {
  position: fixed;
  top: 0;
  right: var(--window-right);
  bottom: 0;
  left: var(--window-left);
  z-index: 999;
  overflow: hidden;
  background: rgba(29, 29, 31, 0.5);
}

.drawer {
  display: flex;
  flex-direction: column;
  width: 86%;
  height: 100%;
  margin-left: auto;
  background: var(--card);
  animation: drawer-in 0.2s ease-out;
}

.drawer-body {
  overflow-y: auto;
  overscroll-behavior: contain;
  flex: 1;
  padding: 16px 14px;
}

.drawer-title {
  margin: 18px 0 10px;
  font-weight: 700;
}

.drawer-title:first-child {
  margin-top: 0;
}

.num {
  color: var(--sub);
  font-size: 12px;
  font-weight: 400;
}

.swatch {
  width: 13px;
  height: 13px;
  border: 1px solid rgba(0, 0, 0, 0.15);
  border-radius: 50%;
}

.price-form {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 10px;
}

.price-input {
  flex: 1;
  min-width: 0;
  height: 34px;
  padding: 0 8px;
  background: var(--fill);
  border-radius: 4px;
  font-size: 14px;
  text-align: center;
}

.drawer-foot {
  display: flex;
  gap: 10px;
  padding: 10px 14px calc(12px + env(safe-area-inset-bottom));
  border-top: 1px solid var(--line);
}

@keyframes drawer-in {
  from {
    transform: translateX(40px);
    opacity: 0;
  }
}
</style>
