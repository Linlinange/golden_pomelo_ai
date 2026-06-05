const api = require('../../utils/request')
const storage = require('../../utils/storage')

Page({
  data: {
    questions: [],
    currentIndex: 0,
    answers: {},
    loading: true,
    submitting: false
  },

  onLoad() {
    this.loadQuestions()
  },

  async loadQuestions() {
    try {
      const questions = await api.getQuestions('MINI')
      this.setData({ questions, loading: false })
    } catch {
      wx.showToast({ title: '加载失败', icon: 'none' })
    }
  },

  selectOption(e) {
    const { qid, oid } = e.currentTarget.dataset
    const answers = { ...this.data.answers }
    if (!answers[qid]) answers[qid] = []
    const idx = answers[qid].indexOf(oid)
    if (idx >= 0) answers[qid].splice(idx, 1)
    else answers[qid] = [oid]
    this.setData({ answers })
  },

  isSelected(qid, oid) {
    const answers = this.data.answers
    return answers[qid] && answers[qid].includes(oid)
  },

  prevQuestion() {
    if (this.data.currentIndex > 0) {
      this.setData({ currentIndex: this.data.currentIndex - 1 })
    }
  },

  async handleNext() {
    const { currentIndex, questions, answers } = this.data
    const q = questions[currentIndex]
    if (!answers[q.id] || !answers[q.id].length) {
      wx.showToast({ title: '请选择一个选项', icon: 'none' })
      return
    }
    if (currentIndex < questions.length - 1) {
      this.setData({ currentIndex: currentIndex + 1 })
    } else {
      await this.submit()
    }
  },

  async submit() {
    this.setData({ submitting: true })
    try {
      const answerList = Object.entries(this.data.answers).map(([qid, oids]) => ({
        questionId: Number(qid),
        optionIds: oids
      }))
      const result = await api.submitQuiz({ answers: answerList, platform: 'MINI' })
      storage.saveRecord(result)
      wx.redirectTo({
        url: '/pages/result/result?data=' + encodeURIComponent(JSON.stringify(result))
      })
    } catch {
      this.setData({ submitting: false })
    }
  }
})
