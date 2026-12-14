<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import type { GoalDetail, GoalPayload, GoalSummary } from '../types'

const open = defineModel<boolean>('open', { required: true })

const props = defineProps<{
  dimensionId: number
  goal?: GoalDetail | GoalSummary | null
  submit: (payload: GoalPayload) => Promise<void>
}>()

const formRef = ref<FormInstance>()
const saving = ref(false)
const form = reactive({
  title: '',
  description: '',
  startDate: '',
  endDate: '',
})

const rules: FormRules = {
  title: [
    { required: true, message: '目标名称必填', trigger: 'blur' },
    { max: 80, message: '目标名称不超过 80 个字', trigger: 'blur' },
  ],
  description: [
    { max: 500, message: '目标说明不超过 500 个字', trigger: 'blur' },
  ],
  startDate: [{ required: true, message: '请选择开始日期', trigger: 'change' }],
  endDate: [
    { required: true, message: '请选择结束日期', trigger: 'change' },
    {
      validator: (_rule, value, callback) => {
        if (value && form.startDate && value < form.startDate) {
          callback(new Error('结束日期不能早于开始日期'))
          return
        }
        callback()
      },
      trigger: 'change',
    },
  ],
}

function localDateString(date: Date) {
  const year = date.getFullYear()
  const month = `${date.getMonth() + 1}`.padStart(2, '0')
  const day = `${date.getDate()}`.padStart(2, '0')
  return `${year}-${month}-${day}`
}

function defaultDates() {
  const today = new Date()
  const end = new Date(today)
  end.setDate(end.getDate() + 90)
  return {
    startDate: localDateString(today),
    endDate: localDateString(end),
  }
}

watch(open, (value) => {
  if (!value) return
  const dates = defaultDates()
  form.title = props.goal?.title ?? ''
  form.description = props.goal?.description ?? ''
  form.startDate = props.goal?.startDate ?? dates.startDate
  form.endDate = props.goal?.endDate ?? dates.endDate
  requestAnimationFrame(() => formRef.value?.clearValidate())
})

async function save() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    await props.submit({
      dimensionId: props.dimensionId,
      title: form.title.trim(),
      description: form.description.trim(),
      startDate: form.startDate,
      endDate: form.endDate,
    })
    open.value = false
  } finally {
    saving.value = false
  }
}
</script>

<template>
  <el-dialog
    v-model="open"
    class="dialog-responsive"
    :title="goal ? '编辑目标' : '新建目标'"
    append-to-body
  >
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-position="top"
      class="dialog-form-grid"
    >
      <el-form-item label="名称" prop="title">
        <el-input
          v-model="form.title"
          maxlength="80"
          show-word-limit
          placeholder="例如：三个月读完 12 本书"
        />
      </el-form-item>
      <el-form-item label="说明" prop="description">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="3"
          maxlength="500"
          show-word-limit
          placeholder="为什么想达成这个目标？"
        />
      </el-form-item>
      <div class="date-grid">
        <el-form-item label="开始日期" prop="startDate">
          <el-date-picker
            v-model="form.startDate"
            type="date"
            value-format="YYYY-MM-DD"
            format="YYYY-MM-DD"
            placeholder="选择开始日期"
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="结束日期" prop="endDate">
          <el-date-picker
            v-model="form.endDate"
            type="date"
            value-format="YYYY-MM-DD"
            format="YYYY-MM-DD"
            placeholder="选择结束日期"
            style="width: 100%"
          />
        </el-form-item>
      </div>
    </el-form>
    <template #footer>
      <el-button @click="open = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="save">保存</el-button>
    </template>
  </el-dialog>
</template>
