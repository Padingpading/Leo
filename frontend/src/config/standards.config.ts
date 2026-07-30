/**
 * Leo 规范文档配置。
 * 文档页只读本文件：改配置 = 改页面内容。
 */

export type ApplyMode = 'always' | 'globs' | 'manual'

export type ConfigValueType = 'boolean' | 'string' | 'string[]' | 'number' | 'enum'

export interface StandardConfigItem {
  /** 配置键 */
  key: string
  /** 显示名 */
  label: string
  /** 值类型 */
  type: ConfigValueType
  /** 当前值 */
  value: string | number | boolean | string[]
  /** 可选枚举 */
  options?: string[]
  /** 说明 */
  description: string
}

export interface StandardRule {
  id: string
  title: string
  summary: string
}

export interface StandardSpec {
  /** 稳定 ID，用于路由 hash / 选中 */
  id: string
  /** 序号（展示用） */
  order: number
  /** 规范名称 */
  name: string
  /** 一句话说明 */
  summary: string
  /** 对应规则文件（仓库内路径） */
  file: string
  /** 加载方式 */
  applyMode: ApplyMode
  /** 预估体积（KB，文档预算用） */
  sizeKb: number
  /** 配置项 */
  configs: StandardConfigItem[]
  /** 硬约束条目 */
  rules: StandardRule[]
}

export interface StandardsDocConfig {
  title: string
  subtitle: string
  budget: {
    /** always 合计建议上限 KB */
    alwaysMaxKb: number
    /** 总索引建议上限 KB */
    indexMaxKb: number
    /** Cursor always tokens 建议 */
    alwaysMaxTokens: number
  }
  bans: string[]
  specs: StandardSpec[]
}

export const standardsDocConfig: StandardsDocConfig = {
  title: 'Leo 规范文档',
  subtitle: '索引 + 各规范配置项。页面内容由 frontend/src/config/standards.config.ts 驱动。',
  budget: {
    alwaysMaxKb: 3,
    indexMaxKb: 5,
    alwaysMaxTokens: 2000,
  },
  bans: [
    '禁止引入 Python 后端或 Spring Boot 3 / JDK 17+ 语法',
    '禁止破坏 /api/v1 与 snake_case 契约',
    '禁止把 29 项细则全部塞进 alwaysApply',
    '禁止提交密钥与生产库口令',
  ],
  specs: [
    {
      id: 'leo-core',
      order: 1,
      name: '总则 / 索引',
      summary: '常驻总则：栈、信封、禁止项、细则索引。',
      file: '.cursor/rules/leo-core.mdc',
      applyMode: 'always',
      sizeKb: 1.1,
      configs: [
        {
          key: 'alwaysApply',
          label: 'alwaysApply',
          type: 'boolean',
          value: true,
          description: '每轮对话常驻；仅本条应为 true。',
        },
        {
          key: 'description',
          label: 'description',
          type: 'string',
          value: 'Leo core standards, bans, and rule index',
          description: '规则选择器展示文案。',
        },
        {
          key: 'globs',
          label: 'globs',
          type: 'string',
          value: '',
          description: 'always 规则不设 globs。',
        },
        {
          key: 'maxKb',
          label: '体积上限 (KB)',
          type: 'number',
          value: 2.5,
          description: '本文件建议不超过该 KB。',
        },
      ],
      rules: [
        { id: 'c1', title: '栈', summary: 'Boot 2.7 + JDK8；Vue3；包名 com.leo.admin。' },
        { id: 'c2', title: '信封', summary: '{code,message,data}；成功 code=0。' },
        { id: 'c3', title: '命名', summary: 'JSON snake_case：page_size、role_ids、is_active。' },
      ],
    },
    {
      id: 'java-layering',
      order: 2,
      name: 'Java 分层',
      summary: 'Controller → Service → Repository → Entity，禁止跨层。',
      file: '.cursor/rules/java-layering.mdc',
      applyMode: 'globs',
      sizeKb: 1.0,
      configs: [
        {
          key: 'alwaysApply',
          label: 'alwaysApply',
          type: 'boolean',
          value: false,
          description: '细则禁止 always。',
        },
        {
          key: 'globs',
          label: 'globs',
          type: 'string[]',
          value: ['backend/**/*.java'],
          description: '打开/编辑匹配文件时加载。',
        },
        {
          key: 'txOn',
          label: '@Transactional 位置',
          type: 'enum',
          value: 'service',
          options: ['service', 'controller', 'repository'],
          description: '事务注解只允许在 service。',
        },
      ],
      rules: [
        { id: 'j1', title: '薄 Controller', summary: '只做校验、调 Service、包 ApiResponse。' },
        { id: 'j2', title: 'DTO 出站', summary: '接口不直接返回 Entity / hashedPassword。' },
        { id: 'j3', title: '权限', summary: '新接口同步权限码与前端按钮门禁。' },
      ],
    },
    {
      id: 'java-jdk8',
      order: 3,
      name: 'JDK 8 语法',
      summary: '禁用 var / List.of / jakarta / stream().toList() 等。',
      file: '.cursor/rules/java-jdk8.mdc',
      applyMode: 'globs',
      sizeKb: 1.0,
      configs: [
        {
          key: 'alwaysApply',
          label: 'alwaysApply',
          type: 'boolean',
          value: false,
          description: '细则禁止 always。',
        },
        {
          key: 'globs',
          label: 'globs',
          type: 'string[]',
          value: ['backend/**/*.java'],
          description: '后端 Java 文件。',
        },
        {
          key: 'javaVersion',
          label: 'java.version',
          type: 'string',
          value: '1.8',
          description: 'pom 必须保持 1.8。',
        },
        {
          key: 'bootVersion',
          label: 'Spring Boot',
          type: 'string',
          value: '2.7.18',
          description: '父 POM 版本。',
        },
        {
          key: 'namespace',
          label: '包命名空间',
          type: 'enum',
          value: 'javax',
          options: ['javax', 'jakarta'],
          description: '必须使用 javax.*。',
        },
      ],
      rules: [
        { id: 'k1', title: '集合', summary: '用 Arrays.asList / Collectors.toList。' },
        { id: 'k2', title: '字符串', summary: '用 trim().isEmpty() 替代 isBlank()。' },
        { id: 'k3', title: 'Security API', summary: 'authorizeRequests + antMatchers。' },
      ],
    },
    {
      id: 'api-contract',
      order: 4,
      name: 'API 契约',
      summary: '/api/v1、snake_case、分页与资源路径保持兼容。',
      file: '.cursor/rules/api-contract.mdc',
      applyMode: 'globs',
      sizeKb: 1.1,
      configs: [
        {
          key: 'alwaysApply',
          label: 'alwaysApply',
          type: 'boolean',
          value: false,
          description: '细则禁止 always。',
        },
        {
          key: 'globs',
          label: 'globs',
          type: 'string[]',
          value: [
            'backend/**/controller/**/*.java',
            'backend/**/dto/**/*.java',
            'frontend/src/api/**/*.ts',
            'frontend/src/types/**/*.ts',
          ],
          description: '后端接口与前端 API 类型。',
        },
        {
          key: 'apiPrefix',
          label: 'apiPrefix',
          type: 'string',
          value: '/api/v1',
          description: '统一前缀，勿改。',
        },
        {
          key: 'naming',
          label: 'JSON 命名',
          type: 'enum',
          value: 'SNAKE_CASE',
          options: ['SNAKE_CASE', 'CAMEL_CASE'],
          description: 'Jackson 策略。',
        },
        {
          key: 'pageParam',
          label: '分页参数',
          type: 'string[]',
          value: ['page', 'page_size'],
          description: '列表查询必用参数名。',
        },
      ],
      rules: [
        { id: 'a1', title: '角色权限路径', summary: '/roles/permissions 必须在 /{id} 之前注册。' },
        { id: 'a2', title: '健康检查', summary: 'POST /health 需传 user_id，返回裸对象，不走 ApiResponse。' },
        { id: 'a3', title: '查询参数', summary: 'page_size / is_active 用 @RequestParam 显式命名。' },
      ],
    },
    {
      id: 'security-rbac',
      order: 5,
      name: '安全 / RBAC',
      summary: 'JWT Bearer + @RequirePermission；超管绕过。',
      file: '.cursor/rules/security-rbac.mdc',
      applyMode: 'globs',
      sizeKb: 1.0,
      configs: [
        {
          key: 'alwaysApply',
          label: 'alwaysApply',
          type: 'boolean',
          value: false,
          description: '细则禁止 always。',
        },
        {
          key: 'globs',
          label: 'globs',
          type: 'string[]',
          value: [
            'backend/**/security/**/*.java',
            'backend/**/config/SecurityConfig.java',
            'frontend/src/stores/auth.ts',
            'frontend/src/utils/auth.ts',
          ],
          description: '鉴权相关前后端文件。',
        },
        {
          key: 'tokenKey',
          label: 'localStorage token key',
          type: 'string',
          value: 'leo_access_token',
          description: '前端存 token 的键名。',
        },
        {
          key: 'jwtAlg',
          label: 'JWT 算法',
          type: 'enum',
          value: 'HS256',
          options: ['HS256'],
          description: '与后端 jjwt 配置一致。',
        },
        {
          key: 'publicPaths',
          label: '匿名路径',
          type: 'string[]',
          value: ['POST /health', 'POST /api/v1/auth/login'],
          description: '仅这些可匿名。',
        },
      ],
      rules: [
        { id: 's1', title: '权限语义', summary: '需拥有注解列出的全部权限码（超管除外）。' },
        { id: 's2', title: '删除保护', summary: '不可删自己、超管、内置 admin 角色。' },
        { id: 's3', title: '401 处理', summary: '前端清 token 并跳转 /login。' },
      ],
    },
    {
      id: 'jpa-data',
      order: 6,
      name: 'JPA / 数据',
      summary: '实体时间戳、JOIN FETCH、分页与种子数据。',
      file: '.cursor/rules/jpa-data.mdc',
      applyMode: 'globs',
      sizeKb: 1.0,
      configs: [
        {
          key: 'alwaysApply',
          label: 'alwaysApply',
          type: 'boolean',
          value: false,
          description: '细则禁止 always。',
        },
        {
          key: 'globs',
          label: 'globs',
          type: 'string[]',
          value: [
            'backend/**/entity/**/*.java',
            'backend/**/repository/**/*.java',
            'backend/**/config/DataInitializer.java',
          ],
          description: '实体与仓储。',
        },
        {
          key: 'ddlAuto',
          label: 'ddl-auto',
          type: 'enum',
          value: 'update',
          options: ['update', 'validate', 'none'],
          description: '开发默认 update。',
        },
        {
          key: 'dialect',
          label: 'Hibernate dialect',
          type: 'string',
          value: 'org.hibernate.dialect.MySQL8Dialect',
          description: 'Boot 2.7 MySQL8。',
        },
      ],
      rules: [
        { id: 'd1', title: '时间戳', summary: '继承 TimestampEntity。' },
        { id: 'd2', title: 'Fetch', summary: '用 JOIN FETCH 辅助方法避免 Lazy 异常。' },
        { id: 'd3', title: 'Seed', summary: '权限同步幂等；有用户则不重置账号。' },
      ],
    },
    {
      id: 'exceptions',
      order: 7,
      name: '异常码',
      summary: '业务异常类与 HTTP/业务码映射。',
      file: '.cursor/rules/exceptions.mdc',
      applyMode: 'globs',
      sizeKb: 0.8,
      configs: [
        {
          key: 'alwaysApply',
          label: 'alwaysApply',
          type: 'boolean',
          value: false,
          description: '细则禁止 always。',
        },
        {
          key: 'globs',
          label: 'globs',
          type: 'string[]',
          value: ['backend/**/exception/**/*.java', 'backend/**/service/**/*.java'],
          description: '异常与抛出处。',
        },
        {
          key: 'successCode',
          label: '成功业务码',
          type: 'number',
          value: 0,
          description: '前端以 code===0 判断成功。',
        },
      ],
      rules: [
        { id: 'e1', title: '映射', summary: '40000/40100/40300/40400/40900/42200/50000。' },
        { id: 'e2', title: '抛出位置', summary: 'Service 抛 AppException 子类。' },
      ],
    },
    {
      id: 'frontend-vue',
      order: 8,
      name: '前端 Vue',
      summary: '布局、路由门禁、品牌与权限指令。',
      file: '.cursor/rules/frontend-vue.mdc',
      applyMode: 'globs',
      sizeKb: 0.8,
      configs: [
        {
          key: 'alwaysApply',
          label: 'alwaysApply',
          type: 'boolean',
          value: false,
          description: '细则禁止 always。',
        },
        {
          key: 'globs',
          label: 'globs',
          type: 'string[]',
          value: ['frontend/src/**/*.{vue,ts}'],
          description: '前端源码。',
        },
        {
          key: 'brand',
          label: '品牌名',
          type: 'string',
          value: 'Leo',
          description: '标题与侧栏文案。',
        },
        {
          key: 'cssPrefix',
          label: 'CSS 变量前缀',
          type: 'string',
          value: '--leo-',
          description: '样式变量前缀。',
        },
      ],
      rules: [
        { id: 'f1', title: '门禁', summary: '路由 meta.permission + v-permission。' },
        { id: 'f2', title: '分层', summary: 'api / stores / views 分离。' },
      ],
    },
    {
      id: 'frontend-api',
      order: 9,
      name: '前端 HTTP',
      summary: 'Axios 基址、信封解包、401 处理。',
      file: '.cursor/rules/frontend-api.mdc',
      applyMode: 'globs',
      sizeKb: 0.7,
      configs: [
        {
          key: 'alwaysApply',
          label: 'alwaysApply',
          type: 'boolean',
          value: false,
          description: '细则禁止 always。',
        },
        {
          key: 'globs',
          label: 'globs',
          type: 'string[]',
          value: ['frontend/src/api/**/*.ts', 'frontend/src/types/**/*.ts'],
          description: 'API 与类型。',
        },
        {
          key: 'baseURL',
          label: 'baseURL',
          type: 'string',
          value: '/api/v1',
          description: '相对路径，走 Vite 代理。',
        },
        {
          key: 'proxyTarget',
          label: 'Vite 代理目标',
          type: 'string',
          value: 'http://127.0.0.1:8000',
          description: '开发代理。',
        },
      ],
      rules: [
        { id: 'h1', title: '解包', summary: 'request() 只返回 data。' },
        { id: 'h2', title: '模块', summary: 'auth/user/role/movie 分文件。' },
      ],
    },
  ],
}

export function getSpecById(id: string): StandardSpec | undefined {
  return standardsDocConfig.specs.find((s) => s.id === id)
}

export function listSpecs(): StandardSpec[] {
  return [...standardsDocConfig.specs].sort((a, b) => a.order - b.order)
}

export function sumAlwaysKb(specs: StandardSpec[] = standardsDocConfig.specs): number {
  return specs
    .filter((s) => s.applyMode === 'always' || s.configs.some((c) => c.key === 'alwaysApply' && c.value === true))
    .reduce((sum, s) => sum + s.sizeKb, 0)
}

export interface NameContentRow {
  name: string
  content: string
}

function formatValue(value: string | number | boolean | string[]): string {
  if (Array.isArray(value)) return value.join(', ')
  return String(value)
}

/** Agent 页面配置列表 */
export function listAgentPageRows(): NameContentRow[] {
  const c = standardsDocConfig
  const rows: NameContentRow[] = [
    { name: '页面标题', content: c.title },
    { name: '页面副标题', content: c.subtitle },
    { name: '索引体积上限 (KB)', content: String(c.budget.indexMaxKb) },
    { name: 'always 体积上限 (KB)', content: String(c.budget.alwaysMaxKb) },
    { name: 'always tokens 上限', content: String(c.budget.alwaysMaxTokens) },
    { name: '当前 always 估算 (KB)', content: String(sumAlwaysKb()) },
    { name: '配置源文件', content: 'frontend/src/config/standards.config.ts' },
    { name: '菜单', content: '代码风格（下拉）' },
    { name: '路由-页面配置', content: '/code-style/agent-page' },
    { name: '路由-规范配置', content: '/code-style/standards' },
    { name: '路由-规范配置项', content: '/code-style/items' },
  ]
  c.bans.forEach((ban, i) => {
    rows.push({ name: `硬禁止 ${i + 1}`, content: ban })
  })
  return rows
}

/** 代码规范配置列表（规范本身） */
export function listCodeStandardRows(): NameContentRow[] {
  return listSpecs().map((s) => ({
    name: `${s.order}. ${s.name}`,
    content: `${s.applyMode} · ${s.sizeKb}KB · ${s.file} · ${s.summary}`,
  }))
}

/** 代码规范配置项列表（展平所有规范下的 configs） */
export function listCodeStandardItemRows(): NameContentRow[] {
  const rows: NameContentRow[] = []
  for (const spec of listSpecs()) {
    for (const item of spec.configs) {
      rows.push({
        name: `${spec.name} / ${item.label || item.key}`,
        content: formatValue(item.value),
      })
    }
  }
  return rows
}
