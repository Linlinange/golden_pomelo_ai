const app = getApp()

Page({
  data: {},
  onLoad() {},
  goQuiz() {
    wx.navigateTo({ url: '/pages/quiz/quiz' })
  },
  goHistory() {
    wx.switchTab({ url: '/pages/history/history' })
  }
})
