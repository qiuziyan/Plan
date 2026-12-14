<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import type { Review, ReviewPayload } from '../types'

const open = defineModel<boolean>('open', { required: true })

const props = defineProps<{
  review?: Review | null
  submit: (payload: ReviewPayload) => Promise<void>
}>()

const formRef = ref<FormInstance>()
const saving = ref(false)
const form = reactive<{
  content: string
  adjustment: string
  reviewDate: string | null
  status: 'pending' | 'done'
}>({
  content: '',
  adjustment: '',
  reviewDate: null,
  status: 'pending',
})

const rules: FormRules = {
  content: [
    { required: true, message: '复盘详情必填', trigger: 'blur' },
    { max: 2000, message: '复盘详情不超过 2000 个字', trigger: 'blur' },
  ],
  adjustment: [
    { max: 1000, message: '调整举措不超过 1000 个字', trigger: 'blur' },
  ],
  reviewDate: [
    {
      validator: (_rule, value, callback) => {
        if (form.status === 'done' && !value) {
          callback(new Error('已完成复盘必须填写完成日期'))
          return
        }
        callback()
      },
      trigger: 'change',
    },
  ],
}

watch(open, (value) => {
  if (!value) return
  form.content = props.review?.content ?? ''
  form.adjustment = props.review?.adjustment ?? ''
  form.reviewDate = props.review?.reviewDate ?? null
  form.status = props.review?.status ?? 'pending'
  requestAnimationFrame(() => formRef.value?.clearValidate())
})

async function save() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    await props.submit({
      content: form.content.trim(),
      adjustment: form.adjustment.trim(),
      reviewDate: form.reviewDate || null,
      status: form.status,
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
    :title="review ? '编辑复盘' : '添加复盘'"
    append-to-body
  >
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-position="top"
      class="dialog-form-grid"
    >
      <el-form-item label="复盘详情" prop="content">
        <el-input
          v-model="form.content"
          type="textarea"
          :rows="4"
          maxlength="2000"
          show-word-limit
          placeholder="发生了什么？哪些地方有效，哪些地方卡住了？"
        />
      </el-form-item>
      <el-form-item label="调整举措" prop="adjustment">
        <el-input
          v-model="form.adjustment"
          type="textarea"
          :rows="3"
          maxlength="1000"
          show-word-limit
          placeholder="下一次准备怎么调整？"
        />
      </el-form-item>
      <div class="date-grid">
        <el-form-item label="完成日期" prop="reviewDate">
          <el-date-picker
            v-model="form.reviewDate"
            type="date"
            value-format="YYYY-MM-DD"
            format="YYYY-MM-DD"
            placeholder="可暂不填写"
            clearable
            style="width: 100%"
          />
        </el-form-item>
        <el-form-item label="完成状态">
          <el-radio-group v-model="form.status">
            <el-radio value="pending">待完成</el-radio>
            <el-radio value="done">已完成</el-radio>
          </el-radio-group>
        </el-form-item>
      </div>
    </el-form>
    <template #footer>
      <el-button @click="open = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="save">保存</el-button>
    </template>
  </el-dialog>
</template>
