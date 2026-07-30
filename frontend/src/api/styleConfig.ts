/** Style config API (代码风格三类列表). */

import { request } from './http'
import type { PageResult } from '@/types'

export type StyleConfigCategory = 'AGENT_PAGE' | 'CODE_STANDARD' | 'CODE_STANDARD_ITEM'

export interface StyleConfigItem {
  id: number
  category: StyleConfigCategory
  name: string
  content: string
  sort_order: number
  agent_page_config_id?: number | null
  agent_page_config_name?: string | null
  code_standard_id?: number | null
  code_standard_name?: string | null
  link_index?: boolean
  created_at: string
  updated_at: string
}

export interface StyleConfigQuery {
  category: StyleConfigCategory
  keyword?: string
  code_standard_id?: number
  agent_page_config_id?: number
  page?: number
  page_size?: number
}

export interface StyleConfigCreatePayload {
  category: StyleConfigCategory
  name: string
  content: string
  sort_order?: number
  agent_page_config_id?: number | null
  code_standard_id?: number | null
  link_index?: boolean
}

export interface StyleConfigUpdatePayload {
  name?: string
  content?: string
  sort_order?: number
  agent_page_config_id?: number | null
  code_standard_id?: number | null
  link_index?: boolean
}

export function listStyleConfigsApi(params: StyleConfigQuery) {
  return request<PageResult<StyleConfigItem>>({
    url: '/style-configs',
    method: 'get',
    params,
  })
}

export function createStyleConfigApi(data: StyleConfigCreatePayload) {
  return request<StyleConfigItem>({
    url: '/style-configs',
    method: 'post',
    data,
  })
}

export function updateStyleConfigApi(
  id: number,
  category: StyleConfigCategory,
  data: StyleConfigUpdatePayload,
) {
  return request<StyleConfigItem>({
    url: `/style-configs/${id}`,
    method: 'put',
    params: { category },
    data,
  })
}

export function deleteStyleConfigApi(id: number, category: StyleConfigCategory) {
  return request<null>({
    url: `/style-configs/${id}`,
    method: 'delete',
    params: { category },
  })
}

export interface AgentsPagePreview {
  id: number
  name: string
  link_index: boolean
  markdown: string
}

/** 预览页面配置整页 Markdown（与 export-agents 写入 AGENTS.md 的该节一致） */
export function previewAgentPageApi(id: number) {
  return request<AgentsPagePreview>({
    url: `/style-configs/agent-pages/${id}/preview`,
    method: 'get',
  })
}

/** 预览全部页面配置（AGENTS.md + 各具体索引全文） */
export function previewAllAgentPagesApi() {
  return request<AgentsPagePreview>({
    url: '/style-configs/agent-pages/preview-all',
    method: 'get',
  })
}
