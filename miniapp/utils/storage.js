const STORAGE_KEY = 'pomelo_quiz_history'

function getHistory() {
  try {
    return wx.getStorageSync(STORAGE_KEY) || []
  } catch { return [] }
}

function saveRecord(result) {
  const history = getHistory()
  history.unshift({
    id: Date.now(),
    time: new Date().toLocaleString(),
    recommendations: result.recommendations || []
  })
  // Keep only 20 records
  if (history.length > 20) history.pop()
  wx.setStorageSync(STORAGE_KEY, history)
}

function clearHistory() {
  wx.setStorageSync(STORAGE_KEY, [])
}

module.exports = { getHistory, saveRecord, clearHistory }
