/** Shared TypeScript domain types. */

export interface ApiResponse<T = unknown> {
  code: number
  message: string
  data: T
}

export interface PageResult<T> {
  items: T[]
  total: number
  page: number
  page_size: number
}

export interface UserBrief {
  id: number
  username: string
  email: string
  full_name?: string | null
  is_superuser: boolean
  roles: string[]
  permissions: string[]
}

export interface RoleBrief {
  id: number
  code: string
  name: string
}

export interface UserItem {
  id: number
  username: string
  email: string
  full_name?: string | null
  is_active: boolean
  is_superuser: boolean
  roles: RoleBrief[]
  created_at: string
  updated_at: string
}

export interface PermissionItem {
  id: number
  code: string
  name: string
  description?: string | null
}

export interface RoleItem {
  id: number
  code: string
  name: string
  description?: string | null
  permissions: PermissionItem[]
  created_at: string
  updated_at: string
}

export interface LoginResult {
  access_token: string
  token_type: string
  expires_in: number
  user: UserBrief
}

export interface UserCreatePayload {
  username: string
  email: string
  password: string
  full_name?: string
  is_active: boolean
  role_ids: number[]
}

export interface UserUpdatePayload {
  email?: string
  full_name?: string
  is_active?: boolean
  password?: string
  role_ids?: number[]
}

export interface RoleCreatePayload {
  code: string
  name: string
  description?: string
  permission_ids: number[]
}

export interface RoleUpdatePayload {
  name?: string
  description?: string
  permission_ids?: number[]
}

export interface MovieItem {
  id: number
  title: string
  director?: string | null
  genre?: string | null
  release_year?: number | null
  duration_minutes?: number | null
  rating?: number | string | null
  description?: string | null
  is_active: boolean
  created_at: string
  updated_at: string
}

export interface MovieCreatePayload {
  title: string
  director?: string
  genre?: string
  release_year?: number
  duration_minutes?: number
  rating?: number
  description?: string
  is_active: boolean
}

export interface MovieUpdatePayload {
  title?: string
  director?: string
  genre?: string
  release_year?: number
  duration_minutes?: number
  rating?: number
  description?: string
  is_active?: boolean
}

export interface CsItem {
  id: number
  name: string
  market_hash_name?: string | null
  category: string
  wear?: string | null
  image_url?: string | null
  quantity: number
  buff_ask_price?: number | string | null
  buff_bid_price?: number | string | null
  youpin_price?: number | string | null
  steam_price?: number | string | null
  cost_price?: number | string | null
  buff_ask_total?: number | string | null
  buff_bid_total?: number | string | null
  youpin_total?: number | string | null
  steam_total?: number | string | null
  cost_total?: number | string | null
  remark?: string | null
  price_synced_at?: string | null
  created_at: string
  updated_at: string
}

export interface CsItemCreatePayload {
  name: string
  market_hash_name?: string
  category: string
  wear?: string
  image_url?: string
  quantity: number
  buff_ask_price?: number | null
  buff_bid_price?: number | null
  youpin_price?: number | null
  steam_price?: number | null
  cost_price?: number | null
  remark?: string
}

export interface CsItemUpdatePayload {
  name?: string
  market_hash_name?: string
  category?: string
  wear?: string
  image_url?: string
  quantity?: number
  buff_ask_price?: number | null
  buff_bid_price?: number | null
  youpin_price?: number | null
  steam_price?: number | null
  cost_price?: number | null
  remark?: string
}

export interface CsItemCategoryStat {
  category: string
  item_types: number
  quantity: number
  buff_ask_total: number | string
  youpin_total: number | string
  steam_total: number | string
}

export interface CsItemStats {
  item_types: number
  total_quantity: number
  total_buff_ask: number | string
  total_buff_bid: number | string
  total_youpin: number | string
  total_steam: number | string
  total_steam_net: number | string
  total_cost: number | string
  last_synced_at?: string | null
  category_stats: CsItemCategoryStat[]
}

export interface CsPriceSyncResult {
  running_skipped: boolean
  total_items?: number
  updated_items?: number
  buff_hit_count?: number
  youpin_hit_count?: number
  steam_hit_count?: number
  usd_to_cny?: number | string
  synced_at?: string | null
  duration_ms?: number
  warnings?: string[]
}
