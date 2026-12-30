import { computed, ref, watch } from 'vue'
import { defineStore } from 'pinia'
import * as api from '@/api/cart'
import type { CartItem } from '@/types/cart'
import { errorText, toastError } from '@/utils/ui'

/** 购物车在底部的第几个（从 0 数） */
const CART_TAB = 2
/** 停手多久才把数量发给后端 */
const SAVE_DELAY = 350

export const useCartStore = defineStore('cart', () => {
  const items = ref<CartItem[]>([])
  const loaded = ref(false)
  const error = ref('')

  /** 能买的和买不了的分开放 */
  const valid = computed(() => items.value.filter((i) => i.valid))
  const invalid = computed(() => items.value.filter((i) => !i.valid))
  const checked = computed(() => valid.value.filter((i) => i.checked))
  const allChecked = computed(() => valid.value.length > 0 && checked.value.length === valid.value.length)
  /** 底部图标上的数字：一共几件 */
  const count = computed(() => valid.value.reduce((sum, i) => sum + i.quantity, 0))

  async function refresh() {
    error.value = ''
    try {
      items.value = await api.fetchCart()
      loaded.value = true
    } catch (err) {
      error.value = errorText(err)
    }
  }

  function clear() {
    items.value = []
    loaded.value = false
    error.value = ''
  }

  /** 先改页面再告诉后端，点了马上有反应；后端没同意就重新取一遍，以后端为准 */
  async function change(request: Promise<unknown>) {
    try {
      await request
    } catch (err) {
      toastError(err)
      await refresh()
    }
  }

  // 连点五下加号，只需要把最后的数量发出去一次。每件商品各等各的
  const timers = new Map<number, ReturnType<typeof setTimeout>>()

  function setQuantity(item: CartItem, quantity: number) {
    item.quantity = quantity
    clearTimeout(timers.get(item.id))
    timers.set(
      item.id,
      setTimeout(() => change(api.updateCartItem(item.id, { quantity })), SAVE_DELAY),
    )
  }

  function setChecked(item: CartItem, value: boolean) {
    item.checked = value
    change(api.updateCartItem(item.id, { checked: value }))
  }

  function setAllChecked(value: boolean) {
    valid.value.forEach((i) => (i.checked = value))
    change(api.checkAllCart(value))
  }

  function remove(ids: number[]) {
    // 删掉的那件可能还等着保存数量，要取消，不然会去改一件不存在的东西
    ids.forEach((id) => clearTimeout(timers.get(id)))
    items.value = items.value.filter((i) => !ids.includes(i.id))
    return change(api.removeCartItems(ids))
  }

  async function add(skuId: number, quantity: number) {
    await api.addToCart(skuId, quantity)
    await refresh()
  }

  watch(count, showBadge)

  /** 底部图标上的件数。不在底部四个页面时设不了，框架会报错，忽略就行，回来时会再设一次 */
  function showBadge() {
    const options = { index: CART_TAB, fail: () => {} }
    if (count.value) uni.setTabBarBadge({ ...options, text: count.value > 99 ? '99+' : String(count.value) })
    else uni.removeTabBarBadge(options)
  }

  return {
    items, loaded, error, valid, invalid, checked, allChecked, count,
    refresh, clear, setQuantity, setChecked, setAllChecked, remove, add, showBadge,
  }
})
