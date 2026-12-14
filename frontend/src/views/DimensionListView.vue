<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../api'
import type { Dimension, DimensionPayload } from '../types'
import DimensionDialog from '../components/DimensionDialog.vue'
import SettingsDialog from '../components/SettingsDialog.vue'

const router = useRouter()
const dimensions = ref<Dimension[]>([])
const loading = ref(true)
const dimensionDialogOpen = ref(false)
const settingsOpen = ref(false)
const editingDimension = ref<Dimension | null>(null)

onMounted(loadDimensions)

async function loadDimensions() {
  loading.value = true
  try {
    dimensions.value = await api.listDimensions()
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editingDimension.value = null
  dimensionDialogOpen.value = true
}

function openEdit(dimension: Dimension) {
  editingDimension.value = dimension
  dimensionDialogOpen.value = true
}

async function saveDimension(payload: DimensionPayload) {
  if (editingDimension.value) {
    await api.updateDimension(editingDimension.value.id, payload)
    ElMessage.success('方向已更新')
  } else {
    await api.createDimension(payload)
    ElMessage.success('方向已创建')
  }
  await loadDimensions()
}

async function deleteDimension(dimension: Dimension) {
  try {
    await ElMessageBox.confirm(
      `删除「${dimension.name}」将同时删除其下 ${dimension.goalCount} 个目标和全部措施、复盘，且不可恢复。`,
      `删除「${dimension.name}」`,
      {
        confirmButtonText: '确认删除',
        cancelButtonText: '取消',
        type: 'warning',
        confirmButtonClass: 'el-button--danger',
      },
    )
    await api.deleteDimension(dimension.id)
    ElMessage.success('方向已删除')
    await loadDimensions()
  } catch (error) {
    if (error === 'cancel' || error === 'close') return
  }
}

function handleDimensionCommand(command: string, dimension: Dimension) {
  if (command === 'edit') {
    openEdit(dimension)
  } else if (command === 'delete') {
    void deleteDimension(dimension)
  }
}

function openDimension(id: number) {
  void router.push(`/dimensions/${id}`)
}

function formatMonthDay(value: string | null) {
  return value ? value.slice(5, 10) : '暂无复盘'
}
</script>

<template>
  <section class="page">
    <header class="page-header">
      <div class="page-heading">
        <p class="eyebrow">Growth map</p>
        <h1 class="page-title">我的方向</h1>
        <p class="page-subtitle">先选清方向，再把想达成的结果拆成今天能做的动作。</p>
      </div>
      <div class="page-actions">
        <button class="text-button" type="button" @click="settingsOpen = true">
          设置
        </button>
        <button class="primary-action desktop-action" type="button" @click="openCreate">
          <span aria-hidden="true">+</span>
          新建方向
        </button>
      </div>
    </header>

    <div v-loading="loading" class="dimension-grid">
      <article
        v-for="dimension in dimensions"
        :key="dimension.id"
        class="dimension-card card"
        role="link"
        tabindex="0"
        :style="{ '--dimension-color': dimension.color }"
        @click="openDimension(dimension.id)"
        @keydown.enter="openDimension(dimension.id)"
      >
        <div class="dimension-card-top">
          <div class="dimension-copy">
            <h2>{{ dimension.name }}</h2>
            <p>{{ dimension.description || '还没有补充描述。' }}</p>
          </div>
          <el-dropdown
            trigger="click"
            @click.stop
            @command="handleDimensionCommand(String($event), dimension)"
          >
            <button
              class="ellipsis-button"
              type="button"
              aria-label="方向操作"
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
        </div>

        <p class="dimension-meta">
          {{ dimension.goalCount }} 个目标 · 平均进度 {{ dimension.avgProgress }}%
        </p>
        <el-progress
          :percentage="dimension.avgProgress"
          :stroke-width="6"
          :show-text="false"
          :color="dimension.color"
        />
        <div class="dimension-footer">
          <span>最近复盘 {{ formatMonthDay(dimension.lastReviewDate) }}</span>
          <span class="open-hint">查看目标 →</span>
        </div>
      </article>
    </div>

    <div v-if="!loading && dimensions.length === 0" class="empty-state">
      <p>还没有方向。先想清楚你想在哪几个方面变好，再点右下角新建。</p>
    </div>

    <button
      class="primary-action floating-action"
      type="button"
      data-label="新建方向"
      aria-label="新建方向"
      @click="openCreate"
    >
      +
    </button>

    <DimensionDialog
      v-model:open="dimensionDialogOpen"
      :dimension="editingDimension"
      :submit="saveDimension"
    />
    <SettingsDialog v-model:open="settingsOpen" @imported="loadDimensions" />
  </section>
</template>

<style scoped lang="scss">
@use '../styles/breakpoints' as bp;

.dimension-grid {
  min-height: 120px;
  display: grid;
  grid-template-columns: minmax(0, 1fr);
  gap: 13px;
}

.dimension-card {
  position: relative;
  min-height: 194px;
  padding: 20px 18px 17px 22px;
  overflow: hidden;
  cursor: pointer;
  transition:
    transform 160ms ease,
    box-shadow 160ms ease,
    border-color 160ms ease;
}

.dimension-card::before {
  position: absolute;
  top: 0;
  bottom: 0;
  left: 0;
  width: 3px;
  background: var(--dimension-color);
  content: '';
}

.dimension-card:hover {
  border-color: color-mix(in srgb, var(--dimension-color) 40%, transparent);
  box-shadow: 0 13px 34px rgba(31, 36, 38, 0.08);
  transform: translateY(-2px);
}

.dimension-card:focus-visible {
  outline: 3px solid color-mix(in srgb, var(--dimension-color) 30%, transparent);
  outline-offset: 2px;
}

.dimension-card-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 8px;
}

.dimension-copy {
  min-width: 0;
}

.dimension-copy h2 {
  margin: 0;
  font-size: 19px;
  line-height: 1.35;
  letter-spacing: -0.02em;
}

.dimension-copy p {
  min-height: 40px;
  margin: 7px 0 16px;
  color: var(--muted);
  font-size: 13px;
  line-height: 1.6;
  display: -webkit-box;
  overflow: hidden;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.dimension-meta {
  margin: 0 0 9px;
  color: #4e595c;
  font-size: 12px;
  font-weight: 650;
}

.dimension-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-top: 14px;
  color: var(--muted);
  font-size: 11px;
}

.open-hint {
  color: var(--dimension-color);
  font-weight: 750;
}

@media (max-width: 767.98px) {
  .page {
    padding-bottom: calc(72px + env(safe-area-inset-bottom));
  }
}

@include bp.tablet {
  .dimension-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 16px;
  }
}

@include bp.desktop {
  .dimension-grid {
    grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  }
}
</style>
