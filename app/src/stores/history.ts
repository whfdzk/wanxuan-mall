import { ref } from 'vue'
import { defineStore } from 'pinia'

const KEY = 'wanxuan_search_history'
const MAX = 12

/** 搜过的词，存在手机本地 */
export const useHistoryStore = defineStore('history', () => {
  const words = ref<string[]>(uni.getStorageSync(KEY) || [])

  function save(next: string[]) {
    words.value = next
    uni.setStorageSync(KEY, next)
  }

  /** 新搜的放最前面，重复的只留一个 */
  function add(word: string) {
    if (word) save([word, ...words.value.filter((w) => w !== word)].slice(0, MAX))
  }

  return { words, add, clear: () => save([]) }
})
