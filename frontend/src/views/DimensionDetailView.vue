<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../api'
import { useDimensionStore } from '../stores/dimension'
import type {
  Dimension,
  DimensionPayload,
  GoalPayload,
  GoalSummary,
} from '../types'
import DimensionDialog from '../components/DimensionDialog.vue'
import GoalDialog from '../components/GoalDialog.vue'
import StatusTag from '../components/StatusTag.vue'

const route = useRoute()
const router = useRouter()
const dimensionStore = useDimensionStore()
const dimensionId = Number(route.params.id)

const dimension = ref<Dimension | null>(null)
const goals = ref<GoalSummary[]>([])
const loading = ref(true)
const dimensionDialogOpen = ref(false)
const goalDialogOpen = ref(false)
const editingGoal = ref<GoalSummary | null>(null)

onMounted(loadPage)
onBeforeUnmount(() => dimensionStore.clearCurrentDimension())

async function loadPage() {
  loading.value = true
  try {
    const [dimensionData, goalData] = await Promise.all([
      api.getDimension(dimensionId),
      api.listGoals(dimensionId),
    ])
    dimension.value = dimensionData
    dimensionStore.setCurrentDimension(dimensionData)
    goals.value = goalData
  } catch {
    void router.replace('/')
  } finally {
    loading.value = false
  }
}

async function saveDimension(payload: DimensionPayload) {
  await api.updateDimension(dimensionId, payload)
  ElMessage.success('方向已更新')
  await loadPage()
}

function openCreateGoal() {
  editingGoal.value = null
  goalDialogOpen.value = true
}

function openEditGoal(goal: GoalSummary) {
  editingGoal.value = goal
  goalDialogOpen.value = true
}

async function saveGoal(payload: GoalPayload) {
  if (editingGoal.value) {
    await api.updateGoal(editingGoal.value.id, payload)
    ElMessage.success('目标已更新')
  } else {
    await api.createGoal({ ...payload, dimensionId })
    ElMessage.success('目标已创建')
  }
  await loadPage()
}

async function deleteGoal(goal: GoalSummary) {
  try {
    await ElMessageBox.confirm(
      `删除「${goal.title}」将同时删除其下全部措施和复盘，且不可恢复。`,
      `删除「${goal.title}」`,
      {
        confirmButtonText: '确认删除',
        cancelButtonText: '取消',
        type: 'warning',
        confirmButtonClass: 'el-button--danger',
      },
    )
    await api.deleteGoal(goal.id)
    ElMessage.success('目标已删除')
    await loadPage()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
  }
}

function handleGoalCommand(command: string, goal: GoalSummary) {
  if (command === 'edit') {
    openEditGoal(goal)
  } else if (command === 'delete') {
    void deleteGoal(goal)
  }
}

function openGoal(id: number) {
  void router.push(`/goals/${id}`)
}

function formatDays(daysLeft: number) {
  if (daysLeft < 0) return `已逾期 ${Math.abs(daysLeft)} 天`
  if (daysLeft === 0) return '今天截止'
  return `剩余 ${daysLeft} 天`
}
</script>

<template>
  <section v-loading="loading" class="page">
    <button class="back-button" type="button" @click="router.push('/')">
      <span aria-hidden="true">←</span>
      我的方向
    </button>

    <header class="page-header detail-header">
      <div class="page-heading">
        <p class="eyebrow">Direction</p>
        <button
          class="direction-title"
          type="button"
          title="编辑方向"
          @click="dimensionDialogOpen = true"
        >
          {{ dimension?.name || '方向' }}
        </button>
        <p v-if="dimension?.description" class="page-subtitle">
          {{ dimension.description }}
        </p>
      </div>
      <div class="page-actions">
        <button
          class="ellipsis-button"
          type="button"
          aria-label="编辑方向"
          @click="dimensionDialogOpen = true"
        >
          ⋯
        </button>
        <button class="primary-action desktop-action" type="button" @click="openCreateGoal">
          <span aria-hidden="true">+</span>
          新建目标
        </button>
      </div>
    </header>

    <div class="summary-bar">
      <span>{{ dimension?.goalCount || 0 }} 个目标</span>
      <span>进行中 {{ dimension?.activeGoalCount || 0 }}</span>
      <strong>平均进度 {{ dimension?.avgProgress || 0 }}%</strong>
    </div>

    <div class="goal-list">
      <article
        v-for="goal in goals"
        :key="goal.id"
        class="goal-card card"
        role="link"
        tabindex="0"
        @click="openGoal(goal.id)"
        @keydown.enter="openGoal(goal.id)"
      >
        <div class="goal-topline">
          <h2 class="goal-heading">{{ goal.title }}</h2>
          <StatusTag
            class="goal-status"
            :status="goal.status"
            :text="goal.statusText"
          />
        </div>

        <div class="goal-period">
          <span>{{ goal.startDate }} — {{ goal.endDate }}</span>
          <strong>{{ formatDays(goal.daysLeft) }}</strong>
        </div>

        <div class="goal-measure">
          措施 {{ goal.achievedMeasureCount }}/{{ goal.measureCount }} 已达成
          <span>· 进度 {{ goal.progress }}%</span>
        </div>

        <div class="goal-progress">
          <el-progress
            :percentage="goal.progress"
            :stroke-width="7"
            :show-text="false"
            color="#2E6B5E"
          />
        </div>

        <el-dropdown
          class="goal-menu"
          trigger="click"
          @click.stop
          @command="handleGoalCommand(String($event), goal)"
        >
          <button
            class="ellipsis-button"
            type="button"
            aria-label="目标操作"
            @click.stop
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

    <div v-if="!loading && goals.length === 0" class="empty-state">
      <p>
        这个方向还没有目标。目标是能被衡量的东西，比如「三个月读完 12
        本书」。
      </p>
    </div>

    <button
      class="primary-action floating-action"
      type="button"
      data-label="新建目标"
      aria-label="新建目标"
      @click="openCreateGoal"
    >
      +
    </button>

    <DimensionDialog
      v-model:open="dimensionDialogOpen"
      :dimension="dimension"
      :submit="saveDimension"
    />
    <GoalDialog
      v-model:open="goalDialogOpen"
      :dimension-id="dimensionId"
      :goal="editingGoal"
      :submit="saveGoal"
    />
  </section>
</template>

<style scoped lang="scss">
@use '../styles/breakpoints' as bp;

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

.detail-header {
  margin-bottom: 16px;
}

.direction-title {
  max-width: 100%;
  padding: 0;
  border: 0;
  color: var(--text);
  background: transparent;
  font-size: clamp(28px, 8vw, 38px);
  font-weight: 780;
  line-height: 1.2;
  letter-spacing: -0.035em;
  text-align: left;
  cursor: pointer;
}

.summary-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px 16px;
  margin-bottom: 18px;
  padding: 12px 14px;
  border-left: 3px solid var(--primary);
  border-radius: 8px;
  color: #596366;
  background: rgba(255, 255, 255, 0.63);
  font-size: 12px;
}

.summary-bar strong {
  color: var(--primary);
}

.goal-list {
  display: grid;
  gap: 11px;
}

.goal-card {
  position: relative;
  min-width: 0;
  padding: 17px 17px 16px;
  display: grid;
  gap: 11px;
  cursor: pointer;
  transition:
    border-color 160ms ease,
    transform 160ms ease,
    box-shadow 160ms ease;
}

.goal-card:hover {
  border-color: rgba(46, 107, 94, 0.28);
  box-shadow: 0 10px 28px rgba(31, 36, 38, 0.07);
  transform: translateY(-1px);
}

.goal-card:focus-visible {
  outline: 3px solid rgba(46, 107, 94, 0.2);
  outline-offset: 2px;
}

.goal-topline {
  min-width: 0;
  padding-right: 42px;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.goal-heading {
  min-width: 0;
  margin: 0;
  overflow-wrap: anywhere;
  font-size: 17px;
  line-height: 1.45;
}

.goal-period {
  display: flex;
  flex-wrap: wrap;
  justify-content: space-between;
  gap: 6px 12px;
  color: var(--muted);
  font-size: 11px;
}

.goal-period strong {
  color: var(--accent);
  font-weight: 700;
}

.goal-measure {
  color: #596366;
  font-size: 12px;
}

.goal-measure span {
  color: var(--muted);
}

.goal-progress {
  min-width: 0;
}

.goal-menu {
  position: absolute;
  top: 7px;
  right: 7px;
}

.goal-menu :deep(.ellipsis-button) {
  background: transparent;
}

@media (max-width: 767.98px) {
  .page {
    padding-bottom: calc(72px + env(safe-area-inset-bottom));
  }
}

@include bp.desktop {
  .back-button {
    min-height: 32px;
  }

  .goal-card {
    grid-template-columns: minmax(0, 1fr) 150px minmax(220px, 1fr);
    grid-template-areas:
      'heading status menu'
      'period measure progress';
    align-items: center;
    gap: 10px 20px;
    padding: 17px 18px;
  }

  .goal-topline {
    display: contents;
  }

  .goal-heading {
    grid-area: heading;
  }

  .goal-status {
    grid-area: status;
    justify-self: end;
  }

  .goal-period {
    grid-area: period;
    justify-content: flex-start;
  }

  .goal-measure {
    grid-area: measure;
    text-align: right;
  }

  .goal-progress {
    grid-area: progress;
  }

  .goal-menu {
    position: static;
    grid-area: menu;
    justify-self: end;
  }
}
</style>
