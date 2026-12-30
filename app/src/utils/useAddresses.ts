import { ref } from 'vue'
import { fetchAddresses } from '@/api/user'
import type { Address } from '@/types/user'
import { toastError } from './ui'

/** 取地址并选中一个：之前选过的优先，其次默认地址，再其次第一个 */
export function useAddresses() {
  const addresses = ref<Address[]>([])
  const selected = ref<Address | null>(null)
  const loaded = ref(false)

  async function refresh() {
    try {
      const list = await fetchAddresses()
      addresses.value = list
      const keep = list.find((a) => a.id === selected.value?.id)
      selected.value = keep ?? list.find((a) => a.isDefault) ?? list[0] ?? null
      loaded.value = true
    } catch (err) {
      toastError(err)
    }
  }

  return { addresses, selected, loaded, refresh }
}
