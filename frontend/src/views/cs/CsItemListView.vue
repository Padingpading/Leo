<template>
  <div class="cs-page">
    <el-row :gutter="14" class="stats-row">
      <el-col :xs="12" :sm="6">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">总件数 / 品种数</div>
          <div class="stat-value">{{ formatInt(stats.total_quantity) }}</div>
          <div class="stat-sub">共 {{ stats.item_types }} 个品种</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">BUFF 在售总估值</div>
          <div class="stat-value primary">{{ formatMoney(stats.total_buff_ask) }}</div>
          <div class="stat-sub">求购保底 {{ formatMoney(stats.total_buff_bid) }}</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">悠悠有品总估值</div>
          <div class="stat-value warning">{{ formatMoney(stats.total_youpin) }}</div>
          <div class="stat-sub">每 2 小时自动同步</div>
        </el-card>
      </el-col>
      <el-col :xs="12" :sm="6">
        <el-card shadow="never" class="stat-card">
          <div class="stat-label">Steam 市场总估值</div>
          <div class="stat-value success">{{ formatMoney(stats.total_steam) }}</div>
          <div class="stat-sub">扣 15% 手续费约 {{ formatMoney(stats.total_steam_net) }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="main-card">
      <div v-if="stats.category_stats && stats.category_stats.length > 0" class="category-bar">
        <el-tag
          :effect="!query.category ? 'dark' : 'plain'"
          class="cat-tag"
          @click="selectCategory('')"
        >
          全部 ({{ formatInt(stats.total_quantity) }})
        </el-tag>
        <el-tag
          v-for="cat in stats.category_stats"
          :key="cat.category"
          :effect="query.category === cat.category ? 'dark' : 'plain'"
          class="cat-tag"
          @click="selectCategory(cat.category)"
        >
          {{ cat.category }} {{ formatInt(cat.quantity) }} · Steam {{ formatMoney(cat.steam_total) }}
        </el-tag>
      </div>

      <div class="toolbar">
        <el-form :inline="true" :model="query" class="search-form">
          <el-form-item label="关键词">
            <el-input
              v-model="query.keyword"
              placeholder="中文名 / 英文名 / 备注"
              clearable
              style="width: 220px"
              @keyup.enter="handleSearch"
            />
          </el-form-item>
          <el-form-item label="类型">
            <el-select v-model="query.category" clearable placeholder="全部" style="width: 140px">
              <el-option v-for="c in CATEGORY_OPTIONS" :key="c" :label="c" :value="c" />
            </el-select>
          </el-form-item>
          <el-form-item label="排序">
            <el-select v-model="query.sort_by" style="width: 140px" @change="handleSearch">
              <el-option label="Steam 小计" value="steam_total" />
              <el-option label="BUFF 小计" value="buff_ask_total" />
              <el-option label="悠悠有品小计" value="youpin_total" />
              <el-option label="数量" value="quantity" />
              <el-option label="Steam 单价" value="steam_price" />
              <el-option label="BUFF 单价" value="buff_ask_price" />
              <el-option label="悠悠有品单价" value="youpin_price" />
              <el-option label="更新时间" value="updated_at" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-select v-model="query.sort_order" style="width: 90px" @change="handleSearch">
              <el-option label="降序" value="desc" />
              <el-option label="升序" value="asc" />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="handleSearch">查询</el-button>
            <el-button @click="handleReset">重置</el-button>
          </el-form-item>
        </el-form>
        <div class="toolbar-actions">
          <span v-if="stats.last_synced_at" class="sync-time">最近同步: {{ formatSyncTime(stats.last_synced_at) }}</span>
          <el-button
            v-permission="'cs:update'"
            :loading="syncing"
            @click="handleSyncPrices"
          >
            立即同步价格
          </el-button>
          <el-button v-permission="'cs:create'" type="primary" @click="openCreate">新建饰品</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="tableData" border stripe>
        <el-table-column label="图片" width="84" align="center">
          <template #default="{ row }">
            <el-image
              v-if="row.image_url"
              :src="row.image_url"
              :preview-src-list="[row.image_url]"
              preview-teleported
              fit="contain"
              class="item-thumb"
              lazy
            >
              <template #error>
                <div class="img-empty">无图</div>
              </template>
            </el-image>
            <div v-else class="img-empty">无图</div>
          </template>
        </el-table-column>

        <el-table-column label="饰品名称" min-width="260">
          <template #default="{ row }">
            <div class="item-name">{{ row.name }}</div>
            <div v-if="row.market_hash_name" class="item-sub">{{ row.market_hash_name }}</div>
          </template>
        </el-table-column>

        <el-table-column label="类型" width="120" align="center">
          <template #default="{ row }">
            <el-tag size="small" :type="categoryTagType(row.category)">{{ row.category }}</el-tag>
          </template>
        </el-table-column>

        <el-table-column prop="wear" label="磨损" width="90" align="center">
          <template #default="{ row }">
            <span>{{ row.wear || '-' }}</span>
          </template>
        </el-table-column>

        <el-table-column label="数量" width="95" align="right">
          <template #default="{ row }">
            <strong>{{ formatInt(row.quantity) }}</strong>
          </template>
        </el-table-column>

        <el-table-column label="BUFF 在售" width="140" align="right">
          <template #default="{ row }">
            <div v-if="row.buff_ask_price !== null && row.buff_ask_price !== undefined">
              <div class="money-main">{{ formatMoney(row.buff_ask_total) }}</div>
              <div class="money-sub">单 {{ formatMoney(row.buff_ask_price) }}</div>
            </div>
            <span v-else class="muted">-</span>
          </template>
        </el-table-column>

        <el-table-column label="BUFF 求购" width="130" align="right">
          <template #default="{ row }">
            <div v-if="row.buff_bid_price !== null && row.buff_bid_price !== undefined">
              <div>{{ formatMoney(row.buff_bid_total) }}</div>
              <div class="money-sub">单 {{ formatMoney(row.buff_bid_price) }}</div>
            </div>
            <span v-else class="muted">-</span>
          </template>
        </el-table-column>

        <el-table-column label="悠悠有品" width="135" align="right">
          <template #default="{ row }">
            <div v-if="row.youpin_price !== null && row.youpin_price !== undefined">
              <div class="money-main youpin">{{ formatMoney(row.youpin_total) }}</div>
              <div class="money-sub">单 {{ formatMoney(row.youpin_price) }}</div>
            </div>
            <span v-else class="muted">-</span>
          </template>
        </el-table-column>

        <el-table-column label="Steam 市场" width="140" align="right">
          <template #default="{ row }">
            <div v-if="row.steam_price !== null && row.steam_price !== undefined">
              <div class="money-main steam">{{ formatMoney(row.steam_total) }}</div>
              <div class="money-sub">单 {{ formatMoney(row.steam_price) }}</div>
            </div>
            <span v-else class="muted">-</span>
          </template>
        </el-table-column>

        <el-table-column prop="remark" label="备注" min-width="120" show-overflow-tooltip>
          <template #default="{ row }">
            <span>{{ row.remark || '-' }}</span>
          </template>
        </el-table-column>

        <el-table-column label="操作" width="120" fixed="right" align="center">
          <template #default="{ row }">
            <el-button v-permission="'cs:update'" type="primary" link @click="openEdit(row)">
              编辑
            </el-button>
            <el-button v-permission="'cs:delete'" type="danger" link @click="handleDelete(row)">
              删除
            </el-button>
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
          :page-sizes="[20, 50, 100, 200]"
          @current-change="fetchList"
          @size-change="handleSearch"
        />
      </div>
    </el-card>

    <el-dialog
      v-model="dialogVisible"
      :title="isEdit ? '编辑 CS 饰品' : '新建 CS 饰品'"
      width="620px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-width="105px">
        <el-form-item label="中文名称" prop="name">
          <el-input v-model="form.name" placeholder="如 千瓦武器箱" />
        </el-form-item>
        <el-form-item label="英文市场名" prop="market_hash_name">
          <el-input v-model="form.market_hash_name" placeholder="如 Kilowatt Case" />
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="饰品类型" prop="category">
              <el-select v-model="form.category" style="width: 100%">
                <el-option v-for="c in CATEGORY_OPTIONS" :key="c" :label="c" :value="c" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="磨损">
              <el-select v-model="form.wear" clearable placeholder="无磨损" style="width: 100%">
                <el-option label="崭新出厂" value="崭新出厂" />
                <el-option label="略有磨损" value="略有磨损" />
                <el-option label="久经沙场" value="久经沙场" />
                <el-option label="破损不堪" value="破损不堪" />
                <el-option label="战痕累累" value="战痕累累" />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="图片 URL">
          <div class="img-input-row">
            <el-input v-model="form.image_url" placeholder="https://community.akamai.steamstatic.com/..." />
            <el-image v-if="form.image_url" :src="form.image_url" fit="contain" class="dialog-thumb" />
          </div>
        </el-form-item>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="数量" prop="quantity">
              <el-input-number v-model="form.quantity" :min="0" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="成本单价">
              <el-input-number
                v-model="form.cost_price"
                :min="0"
                :precision="2"
                :step="0.1"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="BUFF 在售">
              <el-input-number
                v-model="form.buff_ask_price"
                :min="0"
                :precision="2"
                :step="0.1"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="BUFF 求购">
              <el-input-number
                v-model="form.buff_bid_price"
                :min="0"
                :precision="2"
                :step="0.1"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="12">
          <el-col :span="12">
            <el-form-item label="悠悠有品">
              <el-input-number
                v-model="form.youpin_price"
                :min="0"
                :precision="2"
                :step="0.1"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="Steam 单价">
              <el-input-number
                v-model="form.steam_price"
                :min="0"
                :precision="2"
                :step="0.1"
                controls-position="right"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="handleSubmit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import {
  createCsItemApi,
  deleteCsItemApi,
  getCsItemStatsApi,
  listCsItemsApi,
  syncCsItemPricesApi,
  updateCsItemApi,
} from '@/api/csItem'
import type { CsItem, CsItemStats } from '@/types'

const CATEGORY_OPTIONS = ['印花', '武器箱/胶囊', '武器皮肤', '涂鸦', '音乐盒', '探员', '布章', '挂件', '不可交易/纪念品', '其他']

const loading = ref(false)
const syncing = ref(false)
const submitting = ref(false)
const tableData = ref<CsItem[]>([])
const total = ref(0)
const dialogVisible = ref(false)
const isEdit = ref(false)
const editingId = ref<number | null>(null)
const formRef = ref<FormInstance>()

const stats = ref<CsItemStats>({
  item_types: 0,
  total_quantity: 0,
  total_buff_ask: 0,
  total_buff_bid: 0,
  total_youpin: 0,
  total_steam: 0,
  total_steam_net: 0,
  total_cost: 0,
  last_synced_at: null,
  category_stats: [],
})

const query = reactive({
  keyword: '',
  category: '',
  sort_by: 'steam_total',
  sort_order: 'desc',
  page: 1,
  page_size: 20,
})

const form = reactive({
  name: '',
  market_hash_name: '',
  category: '印花',
  wear: '',
  image_url: '',
  quantity: 0,
  buff_ask_price: undefined as number | undefined,
  buff_bid_price: undefined as number | undefined,
  youpin_price: undefined as number | undefined,
  steam_price: undefined as number | undefined,
  cost_price: undefined as number | undefined,
  remark: '',
})

const rules: FormRules = {
  name: [{ required: true, message: '请输入中文名称', trigger: 'blur' }],
  category: [{ required: true, message: '请选择饰品类型', trigger: 'change' }],
  quantity: [{ required: true, message: '请输入数量', trigger: 'blur' }],
}

function toNum(v: number | string | null | undefined): number {
  const n = Number(v ?? 0)
  return Number.isFinite(n) ? n : 0
}

function formatMoney(v: number | string | null | undefined): string {
  return `¥${toNum(v).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`
}

function formatInt(v: number | string | null | undefined): string {
  return Math.round(toNum(v)).toLocaleString('zh-CN')
}

function formatSyncTime(v: string | null | undefined): string {
  if (!v) return '-'
  return v.replace('T', ' ').slice(0, 19)
}

async function handleSyncPrices() {
  syncing.value = true
  try {
    const res = await syncCsItemPricesApi()
    if (res.running_skipped) {
      ElMessage.warning('价格同步任务正在运行中，请稍后再试')
      return
    }
    ElMessage.success(
      `同步完成：更新 ${res.updated_items ?? 0} 种（BUFF ${res.buff_hit_count ?? 0} / 悠悠 ${res.youpin_hit_count ?? 0} / Steam ${res.steam_hit_count ?? 0}）`
    )
    refreshAll()
  } finally {
    syncing.value = false
  }
}

function categoryTagType(category: string): 'primary' | 'success' | 'warning' | 'info' | 'danger' {
  if (category === '武器箱/胶囊') return 'warning'
  if (category === '印花') return 'primary'
  if (category === '武器皮肤') return 'danger'
  if (category === '不可交易/纪念品') return 'info'
  return 'success'
}

async function fetchList() {
  loading.value = true
  try {
    const res = await listCsItemsApi({
      keyword: query.keyword || undefined,
      category: query.category || undefined,
      sort_by: query.sort_by,
      sort_order: query.sort_order,
      page: query.page,
      page_size: query.page_size,
    })
    tableData.value = res.items
    total.value = res.total
  } finally {
    loading.value = false
  }
}

async function fetchStats() {
  stats.value = await getCsItemStatsApi({
    keyword: query.keyword || undefined,
    category: query.category || undefined,
  })
}

async function refreshAll() {
  await Promise.all([fetchList(), fetchStats()])
}

function handleSearch() {
  query.page = 1
  refreshAll()
}

function handleReset() {
  query.keyword = ''
  query.category = ''
  query.sort_by = 'steam_total'
  query.sort_order = 'desc'
  query.page = 1
  refreshAll()
}

function selectCategory(category: string) {
  query.category = category
  query.page = 1
  refreshAll()
}

function resetForm() {
  form.name = ''
  form.market_hash_name = ''
  form.category = '印花'
  form.wear = ''
  form.image_url = ''
  form.quantity = 0
  form.buff_ask_price = undefined
  form.buff_bid_price = undefined
  form.youpin_price = undefined
  form.steam_price = undefined
  form.cost_price = undefined
  form.remark = ''
}

function openCreate() {
  isEdit.value = false
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

function openEdit(row: CsItem) {
  isEdit.value = true
  editingId.value = row.id
  form.name = row.name
  form.market_hash_name = row.market_hash_name || ''
  form.category = row.category || '其他'
  form.wear = row.wear || ''
  form.image_url = row.image_url || ''
  form.quantity = row.quantity ?? 0
  form.buff_ask_price = row.buff_ask_price !== null && row.buff_ask_price !== undefined ? Number(row.buff_ask_price) : undefined
  form.buff_bid_price = row.buff_bid_price !== null && row.buff_bid_price !== undefined ? Number(row.buff_bid_price) : undefined
  form.youpin_price = row.youpin_price !== null && row.youpin_price !== undefined ? Number(row.youpin_price) : undefined
  form.steam_price = row.steam_price !== null && row.steam_price !== undefined ? Number(row.steam_price) : undefined
  form.cost_price = row.cost_price !== null && row.cost_price !== undefined ? Number(row.cost_price) : undefined
  form.remark = row.remark || ''
  dialogVisible.value = true
}

async function handleSubmit() {
  if (!formRef.value) return
  await formRef.value.validate()
  submitting.value = true
  const payload = {
    name: form.name,
    market_hash_name: form.market_hash_name || undefined,
    category: form.category,
    wear: form.wear || undefined,
    image_url: form.image_url || undefined,
    quantity: form.quantity,
    buff_ask_price: form.buff_ask_price ?? null,
    buff_bid_price: form.buff_bid_price ?? null,
    youpin_price: form.youpin_price ?? null,
    steam_price: form.steam_price ?? null,
    cost_price: form.cost_price ?? null,
    remark: form.remark || undefined,
  }
  try {
    if (isEdit.value && editingId.value !== null) {
      await updateCsItemApi(editingId.value, payload)
      ElMessage.success('更新成功')
    } else {
      await createCsItemApi(payload)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    refreshAll()
  } finally {
    submitting.value = false
  }
}

async function handleDelete(row: CsItem) {
  await ElMessageBox.confirm(`确认删除「${row.name}」？`, '提示', { type: 'warning' })
  await deleteCsItemApi(row.id)
  ElMessage.success('删除成功')
  refreshAll()
}

onMounted(() => {
  refreshAll()
})
</script>

<style scoped>
.cs-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.stats-row {
  margin-bottom: 2px;
}

.stat-card {
  border-radius: 6px;
}

.stat-label {
  font-size: 13px;
  color: #6b7280;
}

.stat-value {
  margin-top: 6px;
  font-size: 22px;
  font-weight: 700;
  color: #111827;
}

.stat-value.primary {
  color: #2563eb;
}

.stat-value.warning {
  color: #d97706;
}

.stat-value.success {
  color: #059669;
}

.stat-sub {
  margin-top: 4px;
  font-size: 12px;
  color: #9ca3af;
}

.category-bar {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 14px;
}

.cat-tag {
  cursor: pointer;
}

.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 12px;
}

.search-form :deep(.el-form-item) {
  margin-bottom: 6px;
}

.item-thumb {
  width: 56px;
  height: 44px;
  border-radius: 4px;
  background: #f5f7fa;
  cursor: zoom-in;
}

.img-empty {
  width: 56px;
  height: 44px;
  line-height: 44px;
  font-size: 11px;
  color: #9ca3af;
  background: #f5f7fa;
  border-radius: 4px;
  margin: 0 auto;
}

.item-name {
  font-weight: 500;
  color: #111827;
}

.item-sub {
  font-size: 12px;
  color: #9ca3af;
  margin-top: 2px;
}

.money-main {
  font-weight: 600;
  color: #2563eb;
}

.money-main.steam {
  color: #059669;
}

.money-main.youpin {
  color: #d97706;
}

.toolbar-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.sync-time {
  font-size: 12px;
  color: #6b7280;
}

.money-sub {
  font-size: 12px;
  color: #6b7280;
}

.muted {
  color: #9ca3af;
}

.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.img-input-row {
  display: flex;
  align-items: center;
  gap: 10px;
  width: 100%;
}

.dialog-thumb {
  width: 56px;
  height: 44px;
  flex-shrink: 0;
  border-radius: 4px;
  background: #f5f7fa;
}
</style>
