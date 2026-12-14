<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import type { Measure, MeasurePayload } from '../types'

const open = defineModel<boolean>('open', { required: true })

const props = defineProps<{
  measure?: Measure | null
  submit: (payload: MeasurePayload) => Promise<void>
}>()

const formRef = ref<FormInstance>()
const saving = ref(false)
const form = reactive({
  content: '',
  unit: '次',
  targetCount: 1,
  completedCount: 0,
})

const rules: FormRules = {
  content: [
    { required: true, message: '措施内容必填', trigger: 'blur' },
    { max: 200, message: '措施内容不超过 200 个字', trigger: 'blur' },
  ],
  unit: [{ max: 10, message: '单位不超过 10 个字', trigger: 'blur' }],
}

watch(open, (value) => {
  if (!value) return
  form.content = props.measure?.content ?? ''
  form.unit = props.measure?.unit ?? '次'
  form.targetCount = props.measure?.targetCount ?? 1
  form.completedCount = props.measure?.completedCount ?? 0
  requestAnimationFrame(() => formRef.value?.clearValidate())
})

async function save() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  if (form.targetCount < 1) return

  saving.value = true
  try {
    await props.submit({
      content: form.content.trim(),
      unit: form.unit.trim() || '次',
      targetCount: form.targetCount,
      ...(props.measure ? { completedCount: form.completedCount } : {}),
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
    :title="measure ? '编辑措施' : '添加措施'"
    append-to-body
  >
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-position="top"
      class="dialog-form-grid"
    >
      <el-form-item label="内容" prop="content">
        <el-input
          v-model="form.content"
          type="textarea"
          :rows="2"
          maxlength="200"
          show-word-limit
          placeholder="例如：跑 5 公里"
        />
      </el-form-item>
      <div class="date-grid">
        <el-form-item label="单位">
          <el-input v-model="form.unit" maxlength="10" placeholder="次" />
        </el-form-item>
        <el-form-item label="目标次数">
          <el-input-number
            v-model="form.targetCount"
            :min="1"
            :step="1"
            step-strictly
            style="width: 100%"
          />
        </el-form-item>
      </div>
      <el-form-item v-if="measure" label="已完成次数">
        <el-input-number
          v-model="form.completedCount"
          :min="0"
          :step="1"
          step-strictly
          style="width: 100%"
        />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="open = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="save">保存</el-button>
    </template>
  </el-dialog>
</template>
