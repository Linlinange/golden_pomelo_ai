const api = require('../../utils/request')

Page({
  data: { product: null, loading: true },
  onLoad(options) {
    if (options.id) this.loadProduct(options.id)
  },
  async loadProduct(id) {
    try {
      const product = await api.getProduct(id)
      this.setData({ product, loading: false })
    } catch {
      wx.showToast({ title: '加载失败', icon: 'none' })
      this.setData({ loading: false })
    }
  }
})
