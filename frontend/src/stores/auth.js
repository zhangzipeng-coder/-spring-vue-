import { defineStore } from 'pinia'
import http from '../api/http'

export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('sg_token') || '',
    user: (() => {
      try { return JSON.parse(localStorage.getItem('sg_user') || 'null') } catch (e) { return null }
    })(),
    cartCount: 0
  }),
  getters: {
    isLogin: s => !!s.token && !!s.user,
    isAdmin: s => s.user?.role === 'ADMIN',
    isUser: s => s.user?.role === 'USER'
  },
  actions: {
    setAuth(data) {
      this.token = data.token
      this.user = data.user
      localStorage.setItem('sg_token', data.token)
      localStorage.setItem('sg_user', JSON.stringify(data.user))
    },
    async login(payload) {
      const data = await http.post('/auth/login', payload)
      this.setAuth(data)
      return data
    },
    async register(payload) {
      const data = await http.post('/auth/register', payload)
      this.setAuth(data)
      return data
    },
    async fetchMe() {
      if (!this.token || !this.isUser) return null
      const me = await http.get('/users/me')
      this.user = { ...this.user, ...me }
      localStorage.setItem('sg_user', JSON.stringify(this.user))
      return me
    },
    logout() {
      this.token = ''
      this.user = null
      this.cartCount = 0
      localStorage.removeItem('sg_token')
      localStorage.removeItem('sg_user')
    },
    async refreshCartCount() {
      if (!this.isLogin || !this.isUser) { this.cartCount = 0; return }
      try {
        const cart = await http.get('/cart')
        this.cartCount = cart.totalQuantity || 0
      } catch (e) { /* 忽略角标刷新失败 */ }
    }
  }
})
