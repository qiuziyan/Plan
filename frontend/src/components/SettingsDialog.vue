<script setup lang="ts">
import { ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../api'
import type { ExportPayload } from '../types'

const open = defineModel<boolean>('open', { required: true })
const emit = defineEmits<{ imported: [] }>()

const fileInput = ref<HTMLInputElement>()
const exporting = ref(false)
const importing = ref(false)

function triggerImport() {
  fileInput.value?.click()
}

async function exportData() {
  exporting.value = true
  try {
    const payload = await api.exportAll()
    const blob = new Blob([JSON.stringify(payload, null, 2)], {
      type: 'application/json;charset=utf-8',
    })
    const url = URL.createObjectURL(blob)
    const anchor = document.createElement('a')
    const date = new Date()
    const datePart = [
      date.getFullYear(),
      `${date.getMonth() + 1}`.padStart(2, '0'),
      `${date.getDate()}`.padStart(2, '0'),
    ].join('-')
    anchor.href = url
    anchor.download = `growth-backup-${datePart}.json`
    anchor.click()
    URL.revokeObjectURL(url)
    ElMessage.success('数据已导出')
  } finally {
    exporting.value = false
  }
}

async function readImport(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  input.value = ''
  if (!file) return

  try {
    await ElMessageBox.confirm(
      '导入将覆盖当前账号的全部方向、目标、措施和复盘，且不可恢复。确认继续吗？',
      '将覆盖当前账号全部数据',
      {
        confirmButtonText: '确认覆盖',
        cancelButtonText: '取消',
        type: 'warning',
        confirmButtonClass: 'el-button--danger',
      },
    )
  } catch {
    return
  }

  importing.value = true
  try {
    const payload = JSON.parse(await file.text()) as ExportPayload
    const counts = await api.importAll(payload)
    ElMessage.success(
      `导入完成：${counts.dimensions} 个方向、${counts.goals} 个目标`,
    )
    open.value = false
    emit('imported')
  } catch (error) {
    if (error instanceof SyntaxError) {
      ElMessage.error('JSON 文件格式不正确')
    }
  } finally {
    importing.value = false
  }
}
</script>

<template>
  <el-dialog v-model="open" class="dialog-responsive" title="设置" append-to-body>
    <div class="settings-list">
      <section class="setting-item">
        <div>
          <strong>导出数据</strong>
          <p>下载全部方向、目标、措施与复盘数据。</p>
        </div>
        <el-button :loading="exporting" @click="exportData">导出 JSON</el-button>
      </section>

      <section class="setting-item">
        <div>
          <strong>导入数据</strong>
          <p>选择 JSON 备份。导入前会再次确认覆盖当前账号全部数据。</p>
        </div>
        <el-button type="primary" plain :loading="importing" @click="triggerImport">
          选择文件
        </el-button>
        <input
          ref="fileInput"
          class="file-input"
          type="file"
          accept=".json,application/json"
          @change="readImport"
        />
      </section>

      <p class="storage-note">
        数据保存在本地 <code>./data/growthdb.mv.db</code>，删除该文件并重启后端会清空全部账号与数据。
      </p>
    </div>
  </el-dialog>
</template>

<style scoped lang="scss">
@use '../styles/breakpoints' as bp;

.settings-list {
  display: grid;
  gap: 14px;
}

.setting-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 15px;
  border: 1px solid var(--line);
  border-radius: 12px;
}

.setting-item strong {
  font-size: 15px;
}

.setting-item p {
  margin: 5px 0 0;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.6;
}

.file-input {
  display: none;
}

.storage-note {
  margin: 2px 0;
  padding: 12px;
  color: var(--muted);
  background: #f6f4ef;
  border-radius: 10px;
  font-size: 12px;
  line-height: 1.7;
}

.storage-note code {
  color: var(--text);
}

@media (max-width: 520px) {
  .setting-item {
    align-items: stretch;
    flex-direction: column;
  }
}
</style>
