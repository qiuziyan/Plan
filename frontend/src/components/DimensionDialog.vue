<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import type { Dimension, DimensionPayload } from '../types'

const open = defineModel<boolean>('open', { required: true })

const props = defineProps<{
  dimension?: Dimension | null
  submit: (payload: DimensionPayload) => Promise<void>
}>()

const colors = [
  '#2E6B5E',
  '#6B8FB8',
  '#C9843C',
  '#A65D57',
  '#7A6FA6',
  '#4F7B70',
  '#B67A43',
  '#5F6F78',
]

const formRef = ref<FormInstance>()
const saving = ref(false)
const form = reactive({
  name: '',
  description: '',
  color: colors[0],
})

const rules: FormRules = {
  name: [
    { required: true, message: '方向名称必填', trigger: 'blur' },
    { max: 30, message: '方向名称不超过 30 个字', trigger: 'blur' },
  ],
  description: [
    { max: 200, message: '方向描述不超过 200 个字', trigger: 'blur' },
  ],
}

watch(open, (value) => {
  if (!value) return
  form.name = props.dimension?.name ?? ''
  form.description = props.dimension?.description ?? ''
  form.color = props.dimension?.color ?? colors[0]
  requestAnimationFrame(() => formRef.value?.clearValidate())
})

async function save() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return

  saving.value = true
  try {
    await props.submit({
      name: form.name.trim(),
      description: form.description.trim() || null,
      color: form.color,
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
    :title="dimension ? '编辑方向' : '新建方向'"
    append-to-body
  >
    <el-form
      ref="formRef"
      :model="form"
      :rules="rules"
      label-position="top"
      class="dialog-form-grid"
    >
      <el-form-item label="名称" prop="name">
        <el-input
          v-model="form.name"
          maxlength="30"
          show-word-limit
          placeholder="例如：健康"
        />
      </el-form-item>
      <el-form-item label="描述" prop="description">
        <el-input
          v-model="form.description"
          type="textarea"
          :rows="3"
          maxlength="200"
          show-word-limit
          placeholder="这个方向对你意味着什么？"
        />
      </el-form-item>
      <el-form-item label="颜色">
        <div class="color-grid" role="group" aria-label="方向颜色">
          <button
            v-for="color in colors"
            :key="color"
            type="button"
            class="color-swatch"
            :class="{ selected: form.color === color }"
            :style="{ backgroundColor: color }"
            :aria-label="`选择颜色 ${color}`"
            :aria-pressed="form.color === color"
            @click="form.color = color"
          />
        </div>
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="open = false">取消</el-button>
      <el-button type="primary" :loading="saving" @click="save">保存</el-button>
    </template>
  </el-dialog>
</template>

<style scoped lang="scss">
.color-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 11px;
}

.color-swatch {
  width: 38px;
  height: 38px;
  border: 3px solid #fff;
  border-radius: 50%;
  box-shadow: 0 0 0 1px rgba(31, 36, 38, 0.12);
  cursor: pointer;
  transition:
    transform 150ms ease,
    box-shadow 150ms ease;
}

.color-swatch.selected {
  transform: scale(1.08);
  box-shadow:
    0 0 0 2px #fff,
    0 0 0 4px var(--primary);
}
</style>
