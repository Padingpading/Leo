/** CS2 item inventory API. */

import { request } from '@/api/http'
import type {
  CsItem,
  CsItemCreatePayload,
  CsItemStats,
  CsItemUpdatePayload,
  CsPriceSyncResult,
  PageResult,
} from '@/types'

export interface CsItemListQuery {
  keyword?: string
  category?: string
  sort_by?: string
  sort_order?: string
  page: number
  page_size: number
}

export function listCsItemsApi(params: CsItemListQuery) {
  return request<PageResult<CsItem>>({
    url: '/cs-items',
    method: 'get',
    params,
  })
}

export function getCsItemStatsApi(params?: { keyword?: string; category?: string }) {
  return request<CsItemStats>({
    url: '/cs-items/stats',
    method: 'get',
    params,
  })
}

export function createCsItemApi(data: CsItemCreatePayload) {
  return request<CsItem>({
    url: '/cs-items',
    method: 'post',
    data,
  })
}

export function updateCsItemApi(itemId: number, data: CsItemUpdatePayload) {
  return request<CsItem>({
    url: `/cs-items/${itemId}`,
    method: 'put',
    data,
  })
}

export function deleteCsItemApi(itemId: number) {
  return request<null>({
    url: `/cs-items/${itemId}`,
    method: 'delete',
  })
}

export function syncCsItemPricesApi() {
  return request<CsPriceSyncResult>({
    url: '/cs-items/sync-prices',
    method: 'post',
    timeout: 120000,
  })
}
