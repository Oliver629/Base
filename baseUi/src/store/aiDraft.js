import { defineStore } from 'pinia'

const WANTED_DRAFT_KEY = 'ai_wanted_draft'
const ITEM_DRAFT_KEY = 'ai_item_draft'

function readSessionJson(key) {
  try {
    const raw = sessionStorage.getItem(key)
    return raw ? JSON.parse(raw) : null
  } catch {
    return null
  }
}

export const useAiDraftStore = defineStore('aiDraft', {
  state: () => ({
    wantedDraft: readSessionJson(WANTED_DRAFT_KEY),
    itemDraft: readSessionJson(ITEM_DRAFT_KEY)
  }),

  actions: {
    setWantedDraft(draft) {
      this.wantedDraft = draft || null
      if (draft) {
        sessionStorage.setItem(WANTED_DRAFT_KEY, JSON.stringify(draft))
      } else {
        sessionStorage.removeItem(WANTED_DRAFT_KEY)
      }
    },

    clearWantedDraft() {
      this.setWantedDraft(null)
    },

    setItemDraft(draft) {
      this.itemDraft = draft || null
      if (draft) {
        sessionStorage.setItem(ITEM_DRAFT_KEY, JSON.stringify(draft))
      } else {
        sessionStorage.removeItem(ITEM_DRAFT_KEY)
      }
    },

    clearItemDraft() {
      this.setItemDraft(null)
    }
  }
})
