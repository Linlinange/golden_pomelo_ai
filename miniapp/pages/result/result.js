Page({
  data: {
    result: null
  },
  onLoad(options) {
    if (options.data) {
      try {
        const result = JSON.parse(decodeURIComponent(options.data))
        this.setData({ result })
      } catch {}
    }
  },
  goDetail(e) {
    const pid = e.currentTarget.dataset.pid
    if (pid) wx.navigateTo({ url: '/pages/detail/detail?id=' + pid })
  },
  goQuiz() {
    wx.redirectTo({ url: '/pages/quiz/quiz' })
  }
})
