import { defineStore } from 'pinia'
import http from '../api/http'

export const useShopStore = defineStore('shop', {
  state: () => ({
    favoriteIds: [],
    categories: [],
    loadedFavorites: false,
    loadedCategories: false
  }),
  actions: {
    async loadFavorites(force = false) {
      if (this.loadedFavorites && !force) return
      try {
        const data = await http.get('/favorites', { params: { page: 1, size: 50 } })
        this.favoriteIds = data.list.map(x => x.productId)
        this.loadedFavorites = true
      } catch (e) { /* 未登录或失败时忽略 */ }
    },
    async toggleFavorite(productId) {
      if (this.favoriteIds.includes(productId)) {
        await http.delete(`/favorites/${productId}`)
        this.favoriteIds = this.favoriteIds.filter(id => id !== productId)
        return false
      }
      await http.post(`/favorites/${productId}`)
      this.favoriteIds = [...this.favoriteIds, productId]
      return true
    },
    async loadCategories(force = false) {
      if (this.loadedCategories && !force) return this.categories
      this.categories = await http.get('/categories/tree')
      this.loadedCategories = true
      return this.categories
    },
    reset() {
      this.favoriteIds = []
      this.loadedFavorites = false
    }
  }
})
