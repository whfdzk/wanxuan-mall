<script setup lang="ts">
import { computed } from 'vue'
import { drawArt } from './art'

// 商品图。后端不存图片，只给“画什么”和“什么颜色”，由这里画出来
const props = withDefaults(
  defineProps<{
    art: string
    color?: string
    /** 商品编号：没有颜色的商品按它挑底色 */
    id?: number
    /** 宽除以高，1 是正方形 */
    ratio?: number
    round?: number
  }>(),
  { color: '', id: 0, ratio: 1, round: 4 },
)

const picture = computed(() => drawArt(props.art, props.color, props.id))
const boxStyle = computed(() => ({
  background: picture.value.bg,
  aspectRatio: String(props.ratio),
  borderRadius: `${props.round}px`,
}))
</script>

<template>
  <view class="art-box" :style="boxStyle">
    <!-- 内容全部来自 art 目录里写死的图形，没有用户输入，用 v-html 是安全的 -->
    <svg class="art-svg" viewBox="0 0 200 200" role="img" :aria-label="picture.name" v-html="picture.content" />
  </view>
</template>

<style scoped>
.art-box {
  position: relative;
  overflow: hidden;
  width: 100%;
}

.art-svg {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
}
</style>
