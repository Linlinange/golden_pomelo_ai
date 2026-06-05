import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { api } from '../api/request'

export const useQuizStore = defineStore('quiz', () => {
  const questions = ref([])
  const currentIndex = ref(0)
  const answers = ref({})        // { questionId: [optionIds] }
  const result = ref(null)       // RecommendResultVO
  const loading = ref(false)
  const error = ref('')

  const currentQuestion = computed(() => questions.value[currentIndex.value] || null)
  const totalQuestions = computed(() => questions.value.length)
  const progress = computed(() => {
    if (totalQuestions.value === 0) return 0
    if (result.value) return 100
    return ((currentIndex.value + 1) / totalQuestions.value) * 100
  })
  const isLastQuestion = computed(() => currentIndex.value >= totalQuestions.value - 1)
  const isFirstQuestion = computed(() => currentIndex.value === 0)
  const allAnswered = computed(() => {
    return questions.value.every(q => {
      const ans = answers.value[q.id]
      return ans && ans.length > 0
    })
  })

  function selectOption(questionId, optionId) {
    if (!answers.value[questionId]) answers.value[questionId] = []
    const idx = answers.value[questionId].indexOf(optionId)
    if (idx >= 0) answers.value[questionId].splice(idx, 1)
    else answers.value[questionId].push(optionId)
  }

  function isSelected(questionId, optionId) {
    return answers.value[questionId]?.includes(optionId) || false
  }

  function nextQuestion() { if (!isLastQuestion.value) currentIndex.value++ }
  function prevQuestion() { if (!isFirstQuestion.value) currentIndex.value-- }
  function goToQuestion(index) { if (index >= 0 && index < totalQuestions.value) currentIndex.value = index }

  async function fetchQuestions(platform = 'WEB') {
    loading.value = true
    error.value = ''
    try {
      questions.value = await api.getQuizQuestions(platform)
      answers.value = {}
      currentIndex.value = 0
      result.value = null
    } catch (e) {
      error.value = '加载题目失败，请刷新重试'
    } finally { loading.value = false }
  }

  async function submit(platform = 'WEB') {
    loading.value = true
    error.value = ''
    try {
      const { useUserStore } = await import('../stores/user')
      const userStore = useUserStore()
      const answerList = Object.entries(answers.value).map(([qid, oids]) => ({
        questionId: Number(qid), optionIds: oids
      }))
      result.value = await api.submitQuiz({
        answers: answerList,
        platform,
        userId: Number(userStore.userId) || null,
      })
      return result.value
    } catch (e) {
      error.value = '提交失败，请检查网络后重试'
    } finally { loading.value = false }
  }

  function reset() {
    questions.value = []; currentIndex.value = 0; answers.value = {}; result.value = null
  }

  return {
    questions, currentIndex, answers, result, loading, error,
    currentQuestion, totalQuestions, progress, isLastQuestion, isFirstQuestion, allAnswered,
    selectOption, isSelected, nextQuestion, prevQuestion, goToQuestion,
    fetchQuestions, submit, reset
  }
})
