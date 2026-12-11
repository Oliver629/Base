import { useUserStore } from '@/store/user'

/** v-permission="'system:user:add'" 或 v-permission="['a','b']"（任一满足即可）。 */
export default {
  mounted(el, binding) {
    const store = useUserStore()
    const value = binding.value
    const allowed = Array.isArray(value)
      ? value.some(code => store.hasPermission(code))
      : store.hasPermission(value)

    if (!allowed && el.parentNode) {
      el.parentNode.removeChild(el)
    }
  }
}
