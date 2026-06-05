const BASE = 'http://127.0.0.1:8080/api'

function request(path, options = {}) {
  const { method = 'GET', data } = options
  return new Promise((resolve, reject) => {
    wx.request({
      url: BASE + path,
      method,
      data,
      header: { 'Content-Type': 'application/json' },
      success(res) {
        if (res.statusCode === 200 && res.data.code === 200) {
          resolve(res.data.data)
        } else {
          wx.showToast({ title: res.data.message || '请求失败', icon: 'none' })
          reject(new Error(res.data.message || '请求失败'))
        }
      },
      fail(err) {
        wx.showToast({ title: '网络异常', icon: 'none' })
        reject(err)
      }
    })
  })
}

module.exports = {
  getQuestions: (platform = 'MINI') => request('/quiz/questions?platform=' + platform),
  submitQuiz: (data) => request('/quiz/submit', { method: 'POST', data }),
  getProduct: (id) => request('/products/' + id),
}
