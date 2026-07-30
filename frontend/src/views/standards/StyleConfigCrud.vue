<template>
  <div class="style-config-page">
    <el-card shadow="never">
      <div class="toolbar">
        <el-form :inline="true" :model="query" @submit.prevent>
          <el-form-item v-if="isCodeStandard && filterPageName" label="页面配置">
            <el-tag closable type="info" @close="clearPageFilter">{{ filterPageName }}</el-tag>
          </el-form-item>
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
        <el-button v-if="isAgentPage" @click="openAllPreview">预览</el-button>
        <el-button type="primary" @click="openCreate">新建</el-button>
      </div>

      <el-table v-loading="loading" :data="tableData" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="配置名称" min-width="160" show-overflow-tooltip>
          <template v-if="isAgentPage" #default="{ row }">
            <el-button type="primary" link @click="goStandards(row)">{{ row.name }}</el-button>
          </template>
        </el-table-column>
        <el-table-column
          v-if="showContentColumn"
          prop="content"
          label="配置内容"
          min-width="220"
          show-overflow-tooltip
        />
        <el-table-column
          v-if="isCodeStandard"
          prop="agent_page_config_name"
          label="关联页面配置"
          min-width="160"
          show-overflow-tooltip
        />
        <el-table-column v-if="isAgentPage" label="是否关联索引" width="120">
          <template #default="{ row }">
            <el-tag :type="row.link_index ? 'success' : 'info'" size="small">
              {{ row.link_index ? '是' : '否' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="sort_order" label="排序" width="80" />
        <el-table-column
          label="操作"
          :width="isAgentPage ? 280 : isCodeStandard ? 300 : 200"
          fixed="right"
        >
          <template #default="{ row }">
            <el-button v-if="isAgentPage" type="primary" link @click="goStandards(row)">
              规范配置
            </el-button>
            <el-button
              v-if="isAgentPage || isCodeStandard"
              type="primary"
              link
              :disabled="isCodeStandard && !hasContent(row)"
              @click="openContentView(row)"
            >
              查看内容
            </el-button>
            <el-button v-if="isCodeStandard" type="primary" link @click="openItems(row)">
              配置项
            </el-button>
            <el-button type="primary" link @click="openEdit(row)">编辑</el-button>
            <el-button type="danger" link @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div v-if="enablePagination" class="pager">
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
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑配置' : '新建配置'"
      width="720px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="formRules" label-width="140px">
        <el-form-item label="配置名称" prop="name">
          <el-input v-model="form.name" maxlength="256" show-word-limit />
        </el-form-item>
        <el-form-item label="配置内容" prop="content">
          <el-input
            v-model="form.content"
            type="textarea"
            :rows="12"
            :autosize="{ minRows: 12, maxRows: 24 }"
            :placeholder="isAgentPage ? '选填；不填则不展示配置内容列' : '请输入配置内容'"
          />
        </el-form-item>
        <el-form-item v-if="isCodeStandard" label="关联页面配置" prop="agent_page_config_id">
          <el-select
            v-model="form.agent_page_config_id"
            placeholder="请选择页面配置"
            filterable
            style="width: 100%"
          >
            <el-option
              v-for="opt in agentPageOptions"
              :key="opt.id"
              :label="opt.content ? `${opt.name}（${opt.content}）` : opt.name"
              :value="opt.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item v-if="isAgentPage" label="是否关联索引" prop="link_index">
          <el-switch v-model="form.link_index" active-text="是" inactive-text="否" />
        </el-form-item>
        <el-form-item label="排序" prop="sort_order">
          <el-input-number v-model="form.sort_order" :min="0" :max="999999" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="contentViewVisible"
      :title="contentViewTitle"
      width="860px"
      destroy-on-close
      class="content-preview-dialog"
    >
      <div v-loading="contentViewLoading" class="md-preview" v-html="contentViewHtml" />
      <template #footer>
        <el-button @click="contentViewVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <CodeStandardItemsDialog
      v-if="isCodeStandard"
      v-model:visible="itemsDialogVisible"
      :standard-id="currentStandardId"
      :standard-name="currentStandardName"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import type { FormInstance, FormRules } from 'element-plus'
import { ElMessage, ElMessageBox } from 'element-plus'
import { marked } from 'marked'
import {
  createStyleConfigApi,
  deleteStyleConfigApi,
  listStyleConfigsApi,
  previewAgentPageApi,
  previewAllAgentPagesApi,
  updateStyleConfigApi,
  type StyleConfigCategory,
  type StyleConfigItem,
} from '@/api/styleConfig'
import CodeStandardItemsDialog from './CodeStandardItemsDialog.vue'

const props = withDefaults(
  defineProps<{
    category: StyleConfigCategory
    enablePagination?: boolean
  }>(),
  {
    enablePagination: true,
  },
)

const route = useRoute()
const router = useRouter()

const isCodeStandard = computed(() => props.category === 'CODE_STANDARD')
const isAgentPage = computed(() => props.category === 'AGENT_PAGE')
const showContentColumn = computed(() => {
  if (!isAgentPage.value) return true
  return tableData.value.some((row) => Boolean(row.content && String(row.content).trim()))
})

const loading = ref(false)
const submitting = ref(false)
const dialogVisible = ref(false)
const isEdit = ref(false)
const editingId = ref<number | null>(null)
const tableData = ref<StyleConfigItem[]>([])
const agentPageOptions = ref<StyleConfigItem[]>([])
const total = ref(0)
const formRef = ref<FormInstance>()

const itemsDialogVisible = ref(false)
const currentStandardId = ref(0)
const currentStandardName = ref('')
const filterPageName = ref('')

const contentViewVisible = ref(false)
const contentViewLoading = ref(false)
const contentViewTitle = ref('查看内容')
const contentViewHtml = ref('')

const filterPageId = computed(() => {
  if (!isCodeStandard.value) return undefined
  const raw = route.query.agent_page_config_id
  if (raw == null || raw === '') return undefined
  const id = Number(Array.isArray(raw) ? raw[0] : raw)
  return Number.isFinite(id) && id > 0 ? id : undefined
})

const query = reactive({
  keyword: '',
  page: 1,
  page_size: props.enablePagination ? 10 : 100,
})

const form = reactive({
  name: '',
  content: '',
  sort_order: 0,
  agent_page_config_id: undefined as number | undefined,
  link_index: true,
})

const formRules = computed<FormRules>(() => {
  const base: FormRules = {
    name: [{ required: true, message: '请输入配置名称', trigger: 'blur' }],
  }
  if (!isAgentPage.value) {
    base.content = [{ required: true, message: '请输入配置内容', trigger: 'blur' }]
  }
  if (isCodeStandard.value) {
    base.agent_page_config_id = [
      { required: true, message: '请选择页面配置', trigger: 'change' },
    ]
  }
  return base
})

async function resolveFilterPageName() {
  if (!filterPageId.value) {
    filterPageName.value = ''
    return
  }
  const data = await listStyleConfigsApi({
    category: 'AGENT_PAGE',
    page: 1,
    page_size: 100,
  })
  const found = data.items.find((item) => item.id === filterPageId.value)
  filterPageName.value = found?.name || `ID ${filterPageId.value}`
}

async function fetchList() {
  loading.value = true
  try {
    const data = await listStyleConfigsApi({
      category: props.category,
      keyword: query.keyword || undefined,
      agent_page_config_id: filterPageId.value,
      page: props.enablePagination ? query.page : 1,
      page_size: props.enablePagination ? query.page_size : 100,
    })
    tableData.value = data.items
    total.value = data.total
  } finally {
    loading.value = false
  }
}

async function loadAgentPageOptions() {
  const data = await listStyleConfigsApi({
    category: 'AGENT_PAGE',
    page: 1,
    page_size: 100,
  })
  agentPageOptions.value = data.items
}

function handleSearch() {
  query.page = 1
  fetchList()
}

function handleReset() {
  query.keyword = ''
  handleSearch()
}

function clearPageFilter() {
  router.replace({ path: '/code-style/standards' })
}

function goStandards(row: StyleConfigItem) {
  router.push({
    path: '/code-style/standards',
    query: { agent_page_config_id: String(row.id) },
  })
}

function hasContent(row: StyleConfigItem) {
  return Boolean(row.content && String(row.content).trim())
}

function renderMarkdown(markdown: string) {
  const raw = markdown || ''
  return marked.parse(raw, { async: false, gfm: true, breaks: false }) as string
}

async function openContentView(row: StyleConfigItem) {
  contentViewTitle.value = `查看内容 · ${row.name}`
  contentViewVisible.value = true
  contentViewLoading.value = true
  contentViewHtml.value = ''
  try {
    if (isAgentPage.value) {
      const preview = await previewAgentPageApi(row.id)
      contentViewHtml.value = renderMarkdown(preview.markdown || '')
    } else {
      contentViewHtml.value = renderMarkdown(row.content || '')
    }
  } finally {
    contentViewLoading.value = false
  }
}

async function openAllPreview() {
  contentViewTitle.value = '预览 · 全部页面配置'
  contentViewVisible.value = true
  contentViewLoading.value = true
  contentViewHtml.value = ''
  try {
    const preview = await previewAllAgentPagesApi()
    contentViewHtml.value = renderMarkdown(preview.markdown || '')
  } finally {
    contentViewLoading.value = false
  }
}

function resetForm() {
  form.name = ''
  form.content = ''
  form.sort_order = 0
  form.agent_page_config_id = filterPageId.value
  form.link_index = true
}

function openItems(row: StyleConfigItem) {
  currentStandardId.value = row.id
  currentStandardName.value = row.name
  itemsDialogVisible.value = true
}

async function openCreate() {
  isEdit.value = false
  editingId.value = null
  resetForm()
  if (isCodeStandard.value) {
    await loadAgentPageOptions()
  }
  dialogVisible.value = true
}

async function openEdit(row: StyleConfigItem) {
  isEdit.value = true
  editingId.value = row.id
  form.name = row.name
  form.content = row.content
  form.sort_order = row.sort_order ?? 0
  form.agent_page_config_id = row.agent_page_config_id ?? undefined
  form.link_index = row.link_index !== false
  if (isCodeStandard.value) {
    await loadAgentPageOptions()
  }
  dialogVisible.value = true
}

async function handleSubmit() {
  if (!formRef.value) return
  await formRef.value.validate()
  submitting.value = true
  try {
    if (isEdit.value && editingId.value != null) {
      await updateStyleConfigApi(editingId.value, props.category, {
        name: form.name,
        content: form.content,
        sort_order: form.sort_order,
        agent_page_config_id: isCodeStandard.value ? form.agent_page_config_id : undefined,
        link_index: isAgentPage.value ? form.link_index : undefined,
      })
      ElMessage.success('已更新')
    } else {
      await createStyleConfigApi({
        category: props.category,
        name: form.name,
        content: form.content,
        sort_order: form.sort_order,
        agent_page_config_id: isCodeStandard.value ? form.agent_page_config_id : undefined,
        link_index: isAgentPage.value ? form.link_index : false,
      })
      ElMessage.success('已创建')
    }
    dialogVisible.value = false
    fetchList()
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row: StyleConfigItem) {
  await ElMessageBox.confirm(`确认删除「${row.name}」？`, '提示', { type: 'warning' })
  await deleteStyleConfigApi(row.id, props.category)
  ElMessage.success('已删除')
  fetchList()
}

watch(
  () => filterPageId.value,
  async () => {
    if (!isCodeStandard.value) return
    query.page = 1
    await resolveFilterPageName()
    fetchList()
  },
)

onMounted(async () => {
  if (isCodeStandard.value) {
    await resolveFilterPageName()
  }
  fetchList()
})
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

.md-preview {
  min-height: 240px;
  max-height: 70vh;
  overflow: auto;
  padding: 4px 8px;
  line-height: 1.65;
  color: #303133;
  font-size: 14px;
}

.md-preview :deep(h1),
.md-preview :deep(h2),
.md-preview :deep(h3) {
  margin: 1.1em 0 0.55em;
  font-weight: 600;
  line-height: 1.35;
}

.md-preview :deep(h1) {
  font-size: 1.5em;
}

.md-preview :deep(h2) {
  font-size: 1.28em;
  border-bottom: 1px solid #ebeef5;
  padding-bottom: 0.3em;
}

.md-preview :deep(h3) {
  font-size: 1.1em;
}

.md-preview :deep(p) {
  margin: 0.55em 0;
}

.md-preview :deep(ul),
.md-preview :deep(ol) {
  margin: 0.55em 0;
  padding-left: 1.4em;
}

.md-preview :deep(li) {
  margin: 0.2em 0;
}

.md-preview :deep(blockquote) {
  margin: 0.7em 0;
  padding: 0.35em 0.9em;
  color: #606266;
  border-left: 4px solid #dcdfe6;
  background: #fafafa;
}

.md-preview :deep(table) {
  width: 100%;
  border-collapse: collapse;
  margin: 0.8em 0;
  font-size: 13px;
}

.md-preview :deep(th),
.md-preview :deep(td) {
  border: 1px solid #ebeef5;
  padding: 8px 10px;
  text-align: left;
  vertical-align: top;
}

.md-preview :deep(th) {
  background: #f5f7fa;
  font-weight: 600;
}

.md-preview :deep(code) {
  font-family: Consolas, 'Courier New', monospace;
  font-size: 0.92em;
  background: #f4f4f5;
  padding: 0.1em 0.35em;
  border-radius: 3px;
}

.md-preview :deep(pre) {
  margin: 0.8em 0;
  padding: 12px 14px;
  overflow: auto;
  background: #1e1e1e;
  color: #d4d4d4;
  border-radius: 6px;
}

.md-preview :deep(pre code) {
  background: transparent;
  padding: 0;
  color: inherit;
}

.md-preview :deep(hr) {
  border: none;
  border-top: 1px solid #ebeef5;
  margin: 1.2em 0;
}

.md-preview :deep(a) {
  color: #409eff;
  text-decoration: none;
}

.md-preview :deep(strong) {
  font-weight: 600;
}
</style>
