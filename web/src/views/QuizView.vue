<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useQuizStore } from '../stores/quiz'

const router = useRouter()
const quiz = useQuizStore()
const transitionDir = ref('slide-left')
const shaking = ref(false)

onMounted(async () => {
  await quiz.fetchQuestions('WEB')
})

function handlePrev() {
  transitionDir.value = 'slide-right'
  quiz.prevQuestion()
}

async function handleNext() {
  if (!quiz.answers[quiz.currentQuestion?.id]?.length) {
    shaking.value = true
    setTimeout(() => shaking.value = false, 400)
    return
  }
  if (quiz.isLastQuestion) {
    await quiz.submit('WEB')
    if (quiz.result) router.push('/quiz/result')
  } else {
    transitionDir.value = 'slide-left'
    quiz.nextQuestion()
  }
}
</script>

<template>
  <div class="page container quiz-page">
    <div v-if="quiz.loading && !quiz.questions.length" class="loading">
      <div class="skeleton" style="width:200px;height:12px;margin:0 auto 20px"></div>
      <div class="skeleton" style="width:300px;height:40px;margin:0 auto 30px"></div>
      <div class="skeleton" style="height:60px;margin-bottom:12px" v-for="i in 4" :key="i"></div>
    </div>

    <template v-else-if="quiz.questions.length">
      <!-- Error Banner -->
      <div v-if="quiz.error" class="error-banner">
        <span>{{ quiz.error }}</span>
        <button @click="quiz.error = ''">&times;</button>
      </div>

      <!-- Progress -->
      <div class="progress-bar">
        <div class="progress-fill" :style="{ width: quiz.progress + '%' }"></div>
      </div>
      <div class="progress-dots">
        <span v-for="(q, i) in quiz.questions" :key="q.id"
          class="dot" :class="{
            active: i === quiz.currentIndex,
            done: i < quiz.currentIndex || (i === quiz.currentIndex && quiz.answers[q.id]?.length)
          }"
          role="button" :tabindex="0" :aria-label="'第' + (i + 1) + '题'"
          @click="quiz.goToQuestion(i)" @keydown.enter="quiz.goToQuestion(i)">{{ i + 1 }}</span>
      </div>

      <!-- Question with direction-aware transition -->
      <Transition :name="transitionDir" mode="out-in">
        <div class="question-card" :key="quiz.currentQuestion.id" :class="{ shake: shaking }">
          <span class="q-label">第 {{ quiz.currentIndex + 1 }} / {{ quiz.totalQuestions }} 题</span>
          <h2 class="q-title">{{ quiz.currentQuestion.questionText }}</h2>

          <div class="options">
            <button v-for="opt in quiz.currentQuestion.options" :key="opt.id"
              type="button" class="option-btn"
              :class="{ selected: quiz.isSelected(quiz.currentQuestion.id, opt.id) }"
              @click="quiz.selectOption(quiz.currentQuestion.id, opt.id)">
              <span class="opt-icon" v-if="opt.optionIcon">{{ opt.optionIcon }}</span>
              <span class="opt-text">{{ opt.optionText }}</span>
              <span class="opt-check" v-if="quiz.isSelected(quiz.currentQuestion.id, opt.id)">✓</span>
            </button>
          </div>
        </div>
      </Transition>

      <!-- Navigation -->
      <div class="quiz-nav">
        <button class="btn btn-outline" @click="handlePrev" :disabled="quiz.isFirstQuestion || quiz.loading">上一题</button>
        <button v-if="quiz.loading" class="btn btn-accent" disabled>
          <span class="spinner"></span> 推荐中...
        </button>
        <button v-else class="btn btn-accent" @click="handleNext"
          :disabled="!quiz.answers[quiz.currentQuestion?.id]?.length">
          {{ quiz.isLastQuestion ? '🍊 看看推荐结果' : '下一题 →' }}
        </button>
      </div>
    </template>

    <div v-else class="empty">暂无题目，请联系管理员添加</div>
  </div>
</template>

<style scoped>
.quiz-page { max-width: 640px; padding-top: 100px; padding-bottom: 60px; }

.progress-bar {
  height: 4px; background: var(--border-light); border-radius: 2px;
  margin-bottom: 16px; overflow: hidden;
}
.progress-fill {
  height: 100%; background: linear-gradient(90deg, var(--color-primary), var(--color-accent));
  border-radius: 2px; transition: width .4s var(--ease-out);
}
.progress-dots {
  display: flex; justify-content: center; gap: 12px; margin-bottom: 32px;
}
.dot {
  width: 32px; height: 32px; border-radius: 50%;
  display: flex; align-items: center; justify-content: center;
  font-size: .78rem; font-weight: 600; cursor: pointer;
  background: var(--bg-card); border: 2px solid var(--border-light);
  color: var(--text-hint); transition: all .3s;
}
.dot.active { border-color: var(--color-accent); color: var(--color-accent); }
.dot.done { background: var(--color-primary); border-color: var(--color-primary); color: var(--bg-card); }

.q-label { font-size: .82rem; color: var(--text-hint); }
.q-title { font-size: 1.35rem; font-weight: 700; margin: 8px 0 28px; line-height: 1.5; }

.options { display: flex; flex-direction: column; gap: 12px; }
.option-btn {
  display: flex; align-items: center; gap: 12px;
  padding: 16px 20px; border-radius: var(--radius-md); border: 2px solid var(--border-light);
  background: var(--bg-card); cursor: pointer; font-size: 1rem; font-family: var(--font-body);
  color: var(--text-primary); transition: all .2s;
}
.option-btn:hover { border-color: var(--color-primary); background: var(--color-primary-light); }
.option-btn.selected {
  border-color: var(--color-accent); background: var(--color-accent-light);
  box-shadow: 0 0 0 3px var(--color-accent-light);
}
.opt-icon { font-size: 1.4rem; }
.opt-text { flex: 1; text-align: left; }
.opt-check {
  width: 24px; height: 24px; border-radius: 50%;
  background: var(--color-accent); color: var(--bg-card); font-size: .8rem;
  display: flex; align-items: center; justify-content: center;
}

.quiz-nav {
  display: flex; justify-content: space-between; margin-top: 32px;
  padding-top: 20px; border-top: 1px solid var(--border-light);
}

@media (max-width: 480px) {
  .quiz-page { padding-top: 80px; }
  .q-title { font-size: 1.15rem; }
  .quiz-nav { flex-direction: column; gap: 10px; }
  .quiz-nav .btn { width: 100%; }
}
</style>
