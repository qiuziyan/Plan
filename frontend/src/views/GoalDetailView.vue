<script setup lang="ts">
import { h, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../api'
import type {
  GoalDetail,
  GoalPayload,
  Measure,
  MeasureMutation,
  MeasurePayload,
  Review,
  ReviewPayload,
} from '../types'
import GoalDialog from '../components/GoalDialog.vue'
import MeasureDialog from '../components/MeasureDialog.vue'
import ReviewDialog from '../components/ReviewDialog.vue'
import StatusTag from '../components/StatusTag.vue'

const route = useRoute()
const router = useRouter()
const goalId = Number(route.params.id)

const detail = ref<GoalDetail | null>(null)
const loading = ref(true)
const goalDialogOpen = ref(false)
const measureDialogOpen = ref(false)
const reviewDialogOpen = ref(false)
const editingMeasure = ref<Measure | null>(null)
const editingReview = ref<Review | null>(null)

onMounted(loadGoal)

async function loadGoal() {
  loading.value = true
  try {
    detail.value = await api.getGoal(goalId)
  } catch {
    void router.replace('/')
  } finally {
    loading.value = false
  }
}

async function saveGoal(payload: GoalPayload) {
  if (!detail.value) return
  await api.updateGoal(detail.value.id, payload)
  ElMessage.success('目标已更新')
  await loadGoal()
}

async function closeGoal() {
  if (!detail.value) return
  await api.updateGoal(detail.value.id, { closed: true })
  ElMessage.success('目标已结案')
  await loadGoal()
}

async function deleteGoal() {
  if (!detail.value) return
  const current = detail.value
  try {
    await ElMessageBox.confirm(
      `删除「${current.title}」将同时删除其下 ${current.measures.length} 条措施和 ${current.reviews.length} 条复盘，且不可恢复。`,
      `删除「${current.title}」`,
      {
        confirmButtonText: '确认删除',
        cancelButtonText: '取消',
        type: 'warning',
        confirmButtonClass: 'el-button--danger',
      },
    )
    await api.deleteGoal(current.id)
    ElMessage.success('目标已删除')
    await router.replace(`/dimensions/${current.dimensionId}`)
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
  }
}

function handleGoalCommand(command: string) {
  if (command === 'edit') {
    goalDialogOpen.value = true
  } else if (command === 'close') {
    void closeGoal()
  } else if (command === 'delete') {
    void deleteGoal()
  }
}

function openCreateMeasure() {
  editingMeasure.value = null
  measureDialogOpen.value = true
}

function openEditMeasure(measure: Measure) {
  editingMeasure.value = measure
  measureDialogOpen.value = true
}

async function saveMeasure(payload: MeasurePayload) {
  if (editingMeasure.value) {
    await api.updateMeasure(editingMeasure.value.id, payload)
    ElMessage.success('措施已更新')
  } else {
    await api.createMeasure(goalId, payload)
    ElMessage.success('措施已添加')
  }
  await loadGoal()
}

async function deleteMeasure(measure: Measure) {
  try {
    await ElMessageBox.confirm(
      `删除措施「${measure.content}」后不可恢复。`,
      '删除措施',
      {
        confirmButtonText: '确认删除',
        cancelButtonText: '取消',
        type: 'warning',
        confirmButtonClass: 'el-button--danger',
      },
    )
    await api.deleteMeasure(measure.id)
    ElMessage.success('措施已删除')
    await loadGoal()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
  }
}

function handleMeasureCommand(command: string, measure: Measure) {
  if (command === 'edit') {
    openEditMeasure(measure)
  } else if (command === 'delete') {
    void deleteMeasure(measure)
  }
}

function applyMutation(result: MeasureMutation) {
  if (!detail.value) return
  const index = detail.value.measures.findIndex(
    (item) => item.id === result.measure.id,
  )
  if (index >= 0) {
    detail.value.measures[index] = result.measure
  }
  detail.value.progress = result.goalProgress
  detail.value.status = result.goalStatus
  detail.value.statusText = result.goalStatusText
}

async function increment(measure: Measure) {
  if (measure.finished) return
  const result = await api.incrementMeasure(measure.id)
  applyMutation(result)

  const completed = result.measure
  const countText =
    completed.targetCount === 1
      ? `已完成「${completed.content}」`
      : `已完成 ${completed.completedCount}/${completed.targetCount} ${completed.unit}`

  ElMessage({
    type: 'success',
    duration: 4500,
    dangerouslyUseHTMLString: false,
    message: h(
      'span',
      { class: 'toast-content' },
      [
        h('span', countText),
        h(
          'button',
          {
            class: 'toast-undo',
            type: 'button',
            onClick: () => void undo(completed),
          },
          '撤销',
        ),
      ],
    ),
  })
}

async function undo(measure: Measure) {
  const result = await api.decrementMeasure(measure.id)
  applyMutation(result)
  ElMessage.success('已撤销一次完成记录')
}

function openCreateReview() {
  editingReview.value = null
  reviewDialogOpen.value = true
}

function openEditReview(review: Review) {
  editingReview.value = review
  reviewDialogOpen.value = true
}

async function saveReview(payload: ReviewPayload) {
  if (editingReview.value) {
    await api.updateReview(editingReview.value.id, payload)
    ElMessage.success('复盘已更新')
  } else {
    await api.createReview(goalId, payload)
    ElMessage.success('复盘已添加')
  }
  await loadGoal()
}

async function deleteReview(review: Review) {
  try {
    await ElMessageBox.confirm(
      '删除这条复盘后不可恢复，确认继续吗？',
      '删除复盘',
      {
        confirmButtonText: '确认删除',
        cancelButtonText: '取消',
        type: 'warning',
        confirmButtonClass: 'el-button--danger',
      },
    )
    await api.deleteReview(review.id)
    ElMessage.success('复盘已删除')
    await loadGoal()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
  }
}

function formatDays(daysLeft: number) {
  if (daysLeft < 0) return `已逾期 ${Math.abs(daysLeft)} 天`
  if (daysLeft === 0) return '今天截止'
  return `剩余 ${daysLeft} 天`
}

function formatReviewDate(review: Review) {
  if (!review.reviewDate) return '未填写完成日期'
  return review.reviewDate
}
</script>

<template>
  <section v-loading="loading" class="page goal-detail-page">
    <template v-if="detail">
      <button
        class="back-button"
        type="button"
        @click="router.push(`/dimensions/${detail.dimensionId}`)"
      >
        <span aria-hidden="true">←</span>
        {{ detail.dimensionName }}
      </button>

      <header class="goal-header card">
        <div class="goal-header-main">
          <p class="eyebrow">Goal</p>
          <div class="goal-title-line">
            <h1>{{ detail.title }}</h1>
            <StatusTag :status="detail.status" :text="detail.statusText" />
          </div>
          <button
            class="dimension-link"
            type="button"
            @click="router.push(`/dimensions/${detail.dimensionId}`)"
          >
            所属方向 · {{ detail.dimensionName }}
          </button>
          <p v-if="detail.description" class="goal-description">
            {{ detail.description }}
          </p>
        </div>

        <div class="goal-header-meta">
          <span>{{ detail.startDate }} — {{ detail.endDate }}</span>
          <strong>{{ formatDays(detail.daysLeft) }}</strong>
        </div>

        <div class="goal-total-progress">
          <div>
            <span>总进度</span>
            <strong>{{ detail.progress }}%</strong>
          </div>
          <el-progress
            :percentage="detail.progress"
            :stroke-width="8"
            :show-text="false"
            color="#2E6B5E"
          />
        </div>

        <el-dropdown
          class="goal-header-menu"
          trigger="click"
          @command="handleGoalCommand(String($event))"
        >
          <button class="ellipsis-button" type="button" aria-label="目标操作">
            ⋯
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="edit">编辑</el-dropdown-item>
              <el-dropdown-item v-if="!detail.closed" command="close">
                标记结案
              </el-dropdown-item>
              <el-dropdown-item command="delete" class="danger-action">
                删除
              </el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </header>

      <div class="goal-content-grid">
        <section class="measure-panel">
          <div class="section-title-row">
            <h2 class="section-title">具体措施</h2>
            <el-button class="section-add" text type="primary" @click="openCreateMeasure">
              + 添加
            </el-button>
          </div>

          <div class="measure-list">
            <article
              v-for="measure in detail.measures"
              :key="measure.id"
              class="measure-row card"
              :class="{ finished: measure.finished }"
            >
              <button
                class="circle-action"
                :class="{ finished: measure.finished }"
                type="button"
                :disabled="measure.finished"
                :aria-label="measure.finished ? '已完成' : `完成一次${measure.content}`"
                @click="increment(measure)"
              >
                <span v-if="measure.finished" aria-hidden="true">✓</span>
              </button>

              <div class="measure-body">
                <div class="measure-heading">
                  <h3>{{ measure.content }}</h3>
                  <span class="measure-count">
                    <template v-if="measure.targetCount === 1">
                      {{ measure.finished ? '已完成' : '待完成' }}
                    </template>
                    <template v-else>
                      {{ measure.completedCount }}/{{ measure.targetCount }}
                      {{ measure.unit }}
                    </template>
                  </span>
                </div>
                <el-progress
                  :percentage="measure.progress"
                  :stroke-width="5"
                  :show-text="false"
                  :color="measure.finished ? '#8D979A' : '#2E6B5E'"
                />
              </div>

              <el-dropdown
                trigger="click"
                @command="handleMeasureCommand(String($event), measure)"
              >
                <button
                  class="ellipsis-button measure-menu-button"
                  type="button"
                  aria-label="措施操作"
                >
                  ⋯
                </button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="edit">编辑</el-dropdown-item>
                    <el-dropdown-item command="delete" class="danger-action">
                      删除
                    </el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
            </article>
          </div>

          <div v-if="detail.measures.length === 0" class="empty-state compact-empty">
            <p>还没有具体措施。措施是你能在今天或这周就动手做的事。</p>
          </div>
        </section>

        <section class="review-column">
          <div class="section-title-row">
            <h2 class="section-title">复盘</h2>
            <el-button class="section-add" text type="primary" @click="openCreateReview">
              + 添加
            </el-button>
          </div>

          <div class="review-list">
            <article
              v-for="review in detail.reviews"
              :key="review.id"
              class="review-card card"
            >
              <div class="review-top">
                <div class="review-meta">
                  <span>{{ formatReviewDate(review) }}</span>
                  <StatusTag :status="review.status" :text="review.statusText" />
                </div>
                <el-dropdown
                  trigger="click"
                  @command="
                    (command: string) => {
                      if (command === 'edit') openEditReview(review)
                      if (command === 'delete') void deleteReview(review)
                    }
                  "
                >
                  <button
                    class="ellipsis-button review-menu-button"
                    type="button"
                    aria-label="复盘操作"
                  >
                    ⋯
                  </button>
                  <template #dropdown>
                    <el-dropdown-menu>
                      <el-dropdown-item command="edit">编辑</el-dropdown-item>
                      <el-dropdown-item command="delete" class="danger-action">
                        删除
                      </el-dropdown-item>
                    </el-dropdown-menu>
                  </template>
                </el-dropdown>
              </div>
              <p class="review-content">{{ review.content }}</p>
              <div v-if="review.adjustment" class="review-adjustment">
                <span>调整举措</span>
                <p>{{ review.adjustment }}</p>
              </div>
            </article>
          </div>

          <div v-if="detail.reviews.length === 0" class="empty-state compact-empty">
            <p>
              还没有复盘。做完一段时间后回来看看，写下发生了什么、下次怎么改。
            </p>
          </div>
        </section>
      </div>

      <GoalDialog
        v-model:open="goalDialogOpen"
        :dimension-id="detail.dimensionId"
        :goal="detail"
        :submit="saveGoal"
      />
      <MeasureDialog
        v-model:open="measureDialogOpen"
        :measure="editingMeasure"
        :submit="saveMeasure"
      />
      <ReviewDialog
        v-model:open="reviewDialogOpen"
        :review="editingReview"
        :submit="saveReview"
      />
    </template>
  </section>
</template>

<style scoped lang="scss">
@use '../styles/breakpoints' as bp;

.goal-detail-page {
  min-width: 0;
}

.back-button {
  min-height: 44px;
  margin: -8px 0 14px -10px;
  padding: 0 10px;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  border: 0;
  border-radius: 9px;
  color: var(--muted);
  background: transparent;
  cursor: pointer;
}

.back-button:hover {
  color: var(--primary);
  background: var(--primary-soft);
}

.goal-header {
  position: relative;
  margin-bottom: 20px;
  padding: 20px;
  overflow: hidden;
}

.goal-header::after {
  position: absolute;
  top: -58px;
  right: -55px;
  width: 170px;
  height: 170px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(46, 107, 94, 0.11), transparent 70%);
  content: '';
  pointer-events: none;
}

.goal-header-main {
  padding-right: 46px;
}

.goal-title-line {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 10px;
}

.goal-title-line h1 {
  min-width: 0;
  margin: 0;
  overflow-wrap: anywhere;
  font-size: clamp(24px, 7vw, 34px);
  line-height: 1.25;
  letter-spacing: -0.035em;
}

.dimension-link {
  min-height: 32px;
  margin-top: 7px;
  padding: 0;
  border: 0;
  color: var(--primary);
  background: transparent;
  font-size: 12px;
  font-weight: 700;
  cursor: pointer;
}

.goal-description {
  margin: 9px 0 0;
  color: #596366;
  font-size: 13px;
  line-height: 1.7;
}

.goal-header-meta {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 7px 14px;
  margin-top: 17px;
  padding-top: 13px;
  border-top: 1px solid var(--line);
  color: var(--muted);
  font-size: 11px;
}

.goal-header-meta strong {
  color: var(--accent);
}

.goal-total-progress {
  margin-top: 14px;
  display: grid;
  gap: 7px;
}

.goal-total-progress > div {
  display: flex;
  justify-content: space-between;
  color: var(--muted);
  font-size: 11px;
}

.goal-total-progress strong {
  color: var(--primary);
  font-size: 14px;
}

.goal-header-menu {
  position: absolute;
  z-index: 1;
  top: 9px;
  right: 9px;
}

.goal-header-menu :deep(.ellipsis-button) {
  background: transparent;
}

.goal-content-grid {
  min-width: 0;
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 22px;
}

.measure-panel,
.review-column {
  min-width: 0;
}

.measure-list,
.review-list {
  display: grid;
  gap: 9px;
}

.measure-row {
  min-width: 0;
  padding: 14px 9px 14px 13px;
  display: grid;
  grid-template-columns: 44px minmax(0, 1fr) 44px;
  align-items: center;
  gap: 9px;
  transition:
    background 160ms ease,
    opacity 160ms ease;
}

.circle-action {
  width: 34px;
  height: 34px;
  display: grid;
  place-items: center;
  justify-self: center;
  border: 2px solid #8db1a7;
  border-radius: 50%;
  color: #fff;
  background: #fff;
  font-size: 16px;
  font-weight: 800;
  transition:
    transform 140ms ease,
    background 140ms ease;
}

.circle-action:hover:not(:disabled) {
  background: var(--primary-soft);
  transform: scale(1.06);
}

.circle-action.finished {
  border-color: #86918e;
  background: #86918e;
}

.circle-action:disabled {
  cursor: default;
}

.measure-body {
  min-width: 0;
  display: grid;
  gap: 9px;
}

.measure-heading {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.measure-heading h3 {
  min-width: 0;
  margin: 0;
  overflow-wrap: anywhere;
  font-size: 14px;
  line-height: 1.55;
}

.measure-count {
  flex-shrink: 0;
  color: var(--muted);
  font-size: 11px;
  white-space: nowrap;
}

.measure-menu-button {
  justify-self: center;
  background: transparent;
}

.measure-row.finished {
  color: var(--muted);
  background: #f5f4f1;
}

.measure-row.finished .measure-heading h3 {
  text-decoration: line-through;
}

.review-card {
  padding: 16px;
}

.review-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.review-meta {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 7px;
  color: var(--muted);
  font-size: 11px;
}

.review-menu-button {
  background: transparent;
}

.review-content {
  margin: 11px 0 0;
  color: #333c3e;
  font-size: 13px;
  line-height: 1.76;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.review-adjustment {
  margin-top: 13px;
  padding: 11px 12px;
  border-left: 2px solid var(--accent);
  border-radius: 7px;
  background: #fbf6ee;
}

.review-adjustment span {
  color: var(--accent);
  font-size: 11px;
  font-weight: 750;
}

.review-adjustment p {
  margin: 5px 0 0;
  color: #5d5144;
  font-size: 12px;
  line-height: 1.65;
  white-space: pre-wrap;
  overflow-wrap: anywhere;
}

.compact-empty {
  min-height: 150px;
  padding: 24px 18px;
  font-size: 12px;
}

@include bp.desktop {
  .back-button {
    min-height: 32px;
  }

  .goal-header {
    padding: 22px 24px;
  }

  .goal-content-grid {
    grid-template-columns: minmax(0, 1.35fr) minmax(320px, 1fr);
    align-items: start;
    gap: 24px;
  }

  .review-column {
    position: sticky;
    top: 88px;
    max-height: calc(100vh - 120px);
    padding-right: 2px;
    overflow-y: auto;
  }

  .measure-row {
    grid-template-columns: 40px minmax(0, 1fr) 36px;
    padding-left: 12px;
  }
}
</style>
