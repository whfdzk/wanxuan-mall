// 只引入用到的柱状图和提示框，整包引入会多出好几百 KB
import { BarChart, type BarSeriesOption } from 'echarts/charts'
import {
  GridComponent,
  TooltipComponent,
  type GridComponentOption,
  type TooltipComponentOption,
} from 'echarts/components'
import * as echarts from 'echarts/core'
import type { ComposeOption } from 'echarts/core'
import { CanvasRenderer } from 'echarts/renderers'

echarts.use([BarChart, GridComponent, TooltipComponent, CanvasRenderer])

export type ChartOption = ComposeOption<BarSeriesOption | GridComponentOption | TooltipComponentOption>

export interface BarInput {
  labels: string[]
  values: number[]
  /** 提示框里的数字怎么写 */
  format: (value: number) => string
  /** 要标成黄色的那根柱子，比如今天、这个小时 */
  highlight?: number
  /** 画在黑板上（秒杀看板）时，字和线要换成浅色 */
  dark?: boolean
  /** 每秒刷新的图关掉动画，不然柱子一直在跳 */
  still?: boolean
}

/** 全站的柱状图都一个样式，写一处就行 */
export function barOption(input: BarInput): ChartOption {
  const text = input.dark ? '#A8A79F' : '#6F6E68'
  const line = input.dark ? '#3A3A3C' : '#ECEBE5'
  return {
    animation: !input.still,
    textStyle: { fontFamily: 'Segoe UI, PingFang SC, Microsoft YaHei, sans-serif' },
    grid: { left: 0, right: 4, top: 14, bottom: 0, containLabel: true },
    tooltip: {
      trigger: 'axis',
      axisPointer: { type: 'shadow', shadowStyle: { color: input.dark ? '#FFFFFF14' : '#1D1D1F0A' } },
      borderColor: '#1D1D1F',
      borderRadius: 0,
      textStyle: { color: '#1D1D1F', fontSize: 12 },
      valueFormatter: (value) => input.format(Number(value)),
    },
    xAxis: {
      type: 'category',
      data: input.labels,
      axisTick: { show: false },
      axisLine: { lineStyle: { color: input.dark ? '#6F6E68' : '#1D1D1F' } },
      axisLabel: { color: text, fontSize: 11 },
    },
    yAxis: {
      type: 'value',
      minInterval: 1,
      splitNumber: 3,
      splitLine: { lineStyle: { color: line } },
      axisLabel: { color: text, fontSize: 11 },
    },
    series: [
      {
        type: 'bar',
        barMaxWidth: 28,
        barCategoryGap: '28%',
        itemStyle: { color: input.dark ? '#FFCF33' : '#1D1D1F' },
        data: input.values.map((value, index) =>
          index === input.highlight ? { value, itemStyle: { color: '#FFCF33' } } : value,
        ),
      },
    ],
  }
}

export { echarts }
