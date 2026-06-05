const storage = require('../../utils/storage')

Page({
  data: { history: [] },
  onShow() {
    this.setData({ history: storage.getHistory() })
  },
  goDetail(e) {
    const pid = e.currentTarget.dataset.pid
    if (pid) wx.navigateTo({ url: '/pages/detail/detail?id=' + pid })
  },
  clearAll() {
    wx.showModal({
      title: '确认清空',
      content: '确定要清空所有推荐记录吗？',
      success: (res) => {
        if (res.confirm) {
          storage.clearHistory()
          this.setData({ history: [] })
        }
      }
    })
  }
})
