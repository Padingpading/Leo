<template>
  <el-dialog
    :model-value="visible"
    :title="`配置项 - ${standardName}`"
    width="860px"
    destroy-on-close
    @close="emit('update:visible', false)"
  >
    <div class="toolbar">
      <el-form :inline="true" :model="query" @submit.prevent>
        <el-form-item label="关键词">
          <el-input
            v-model="query.keyword"
            placeholder="配置名称/内容"
            clearable
            @keyup.enter="handleSearch"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
          <el-button @click="handleReset">重置</el-button>
        </el-form-item>
      </el-form>
      <el-button type="primary" @click="openCreate">新建</el-button>
    </div>

    <el-table v-loading="loading" :data="tableData" border stripe max-height="420">
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="name" label="配置名称" min-width="160" show-overflow-tooltip />
      <el-table-column prop="content" label="配置内容" min-width="240" show-overflow-tooltip />
      <el-table-column prop="sort_order" label="排序" width="80" />
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <el-button type="primary" link @click="openEdit(row)">编辑</el-button>
          <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager">
      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.page_size"
        background
        layout="total, sizes, prev, pager, next"
        :total="total"
        :page-sizes="[10, 20, 50]"
        @current-change="fetchList"
        @size-change="handleSearch"
      />
    </div>

    <el-dialog
      v-model="formVisible"
      :title="isEdit ? '编辑配置项' : '新建配置项'"
      width="720px"
      append-to-body
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="100px">
        <el-form-item label="配置名称" prop="name">
          <el-input v-model="form.name" maxlength="256" show-word-limit />
        </el-form-item>
        <el-form-item label="配置内容" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="12"
            :autosize="{ minRows: 12, maxRows: 24 }"
          />
        </el-form-item>
        <el-form-item label="排序" prop="sort_order">
          <el-input-number v-model="form.sort_order" :min="0" :max="999999" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">保存</el-button>
      </template>
    </el-dialog>
  </el-dialog>
</template>

<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createStyleConfigApi,
  deleteStyleConfigApi,
  listStyleConfigsApi,
  updateStyleConfigApi,
  type StyleConfigItem,
} from '@/api/styleConfig'

const props = defineProps<{
  visible: boolean
  standardId: number
  standardName: string
}>()

const emit = defineEmits<{
  (e: 'update:visible', value: boolean): void
}>()

const loading = ref(false)
const submitting = ref(false)
const formVisible = ref(false)
const isEdit = ref(false)
const editingId = ref<number | null>(null)
const tableData = ref<StyleConfigItem[]>([])
const total = ref(0)
const formRef = ref<FormInstance>()

const query = reactive({
  keyword: '',
  page: 1,
  page_size: 10,
})

const form = reactive({
  name: '',
  content: '',
  sort_order: 0,
})

const formRules: FormRules = {
  name: [{ required: true, message: '请输入配置名称', trigger: 'blur' }],
  content: [{ required: true, message: '请输入配置内容', trigger: 'blur' }],
}

async function fetchList() {
  if (!props.standardId) return
  loading.value = true
  try {
    const data = await listStyleConfigsApi({
      category: 'CODE_STANDARD_ITEM',
      keyword: query.keyword || undefined,
      code_standard_id: props.standardId,
      page: query.page,
      page_size: query.page_size,
    })
    tableData.value = data.items
    total.value = data.total
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.page = 1
  fetchList()
}

function handleReset() {
  query.keyword = ''
  handleSearch()
}

function resetForm() {
  form.name = ''
  form.content = ''
  form.sort_order = 0
}

function openCreate() {
  isEdit.value = false
  editingId.value = null
  resetForm()
  formVisible.value = true
}

function openEdit(row: StyleConfigItem) {
  isEdit.value = true
  editingId.value = row.id
  form.name = row.name
  form.content = row.content
  form.sort_order = row.sort_order ?? 0
  formVisible.value = true
}

async function handleSubmit() {
  if (!formRef.value) return
  await formRef.value.validate()
  submitting.value = true
  try {
    if (isEdit.value && editingId.value != null) {
      await updateStyleConfigApi(editingId.value, 'CODE_STANDARD_ITEM', {
        name: form.name,
        content: form.content,
        sort_order: form.sort_order,
        code_standard_id: props.standardId,
      })
      ElMessage.success('已更新')
    } else {
      await createStyleConfigApi({
        category: 'CODE_STANDARD_ITEM',
        name: form.name,
        content: form.content,
        sort_order: form.sort_order,
        code_standard_id: props.standardId,
      })
      ElMessage.success('已创建')
    }
    formVisible.value = false
    fetchList()
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row: StyleConfigItem) {
  await ElMessageBox.confirm(`确认删除「${row.name}」？`, '提示', { type: 'warning' })
  await deleteStyleConfigApi(row.id, 'CODE_STANDARD_ITEM')
  ElMessage.success('已删除')
  fetchList()
}

watch(
  () => props.visible,
  (val) => {
    if (val) {
      query.keyword = ''
      query.page = 1
      fetchList()
    }
  },
)
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.pager {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}
</style>
