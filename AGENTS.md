# Leo Agent Guide

Spring Boot 2.7 (JDK 8) + Vue 3 RBAC admin. API: `/api/v1`, snake_case, envelope `{code,message,data}`.

## Hard bans（Leo 栈）

- Do not reintroduce Python backend or Spring Boot 3 / JDK 17+ syntax (`var`, `List.of`, `jakarta.*`, `.toList()`).
- Do not break API contract or frontend field names (`page_size`, `role_ids`, `is_active`, …).
- Do not commit secrets; keep DB credentials in local config only.
- Do not put business logic in Controllers or SQL in Controllers.
- Do not expand always-on rules; put details in `.cursor/rules/*.mdc` with globs.

## Stack

| Layer | Path | Notes |
|-------|------|-------|
| Backend | `backend/` | Java 8, Boot 2.7, JPA, Security JWT |
| Frontend | `frontend/` | Vue 3 + TS + Pinia + Element Plus |
| Package | `com.leo.admin` | controller → service → repository → entity |
| Style docs | `docs/agents/` | 由库导出；细则在 `docs/agents/indexes/` |

## Cursor 如何使用 docs 规范

1. 本文件（仓库根 `AGENTS.md`）会被 Cursor **自动加载**。
2. 下方「代码风格」正文来自 `docs/agents/`，写代码时必须遵守。
3. `docs/agents/indexes/*.md` 已同步为 `.cursor/rules/docs-*.mdc`（`alwaysApply: false` + globs）；**改匹配层文件时 Cursor 自动注入对应细则**。
4. 仍可用 `@docs/agents/indexes/接口层.md` 或 `@.cursor/rules/docs-controller.mdc` 显式引用。
5. 库数据变更后：`POST /api/v1/style-configs/export-agents` → 同步根 `AGENTS.md` → **再同步对应 `docs-*.mdc` 正文**。

## Rule index（Leo）

| # | Topic | File | When |
|---|-------|------|------|
| 1 | 代码风格（docs 总则） | `.cursor/rules/code-style-docs.mdc` | always |
| 2 | 定时任务入口 | `.cursor/rules/docs-job-entry.mdc` | job / `*Job` |
| 3 | 业务编排 | `.cursor/rules/docs-biz-orchestration.mdc` | biz / `*BizService` |
| 4 | 后台编排 | `.cursor/rules/docs-admin-orchestration.mdc` | service / manage |
| 5 | 数据服务 | `.cursor/rules/docs-data-service.mdc` | ServiceImpl / repository |
| 6 | 数据模型与 Mapper | `.cursor/rules/docs-data-model-mapper.mdc` | entity / DO / Mapper |
| 7 | 接口层 | `.cursor/rules/docs-controller.mdc` | controller |
| 8 | 出站调用 | `.cursor/rules/docs-outbound-client.mdc` | client |
| 9 | 渠道适配 | `.cursor/rules/docs-channel-adapter.mdc` | channel |
| 10 | 过滤器与处理器 | `.cursor/rules/docs-filter-handler.mdc` | filter / handler |
| 11 | 缓存与锁 | `.cursor/rules/docs-cache-lock.mdc` | cache / Redis / Lock |
| 12 | 入参出参模型 | `.cursor/rules/docs-req-vo-dto.mdc` | dto / Req / VO |
| 13 | 枚举与常量 | `.cursor/rules/docs-enum-constant.mdc` | enums / Constants |
| 14 | 配置类 | `.cursor/rules/docs-config-properties.mdc` | config / Properties |
| 15 | 异常与返回体 | `.cursor/rules/docs-exception-result.mdc` | exception / Result |
| 16 | 鉴权注解 | `.cursor/rules/docs-auth-annotation.mdc` | security / controller |

---

# 代码风格规范（docs/agents）

写本仓库代码时遵守下文。只约束**风格与写法**，不绑定具体业务类名。

## 原则

1. 过程式写业务；中文短注释分段；不过度抽象。
2. 异常路径提前 return：空列表 / true / false / null。
3. 对象用 new + setter；依赖用字段 @Autowired；模型用 @Data，业务类用 @Slf4j。
4. 日志统一：[[类名.方法名]] 中文说明 key:{}，对象用 JSON.toJSONString。
5. 分层清晰：接口层薄、编排层厚、数据层只做 CRUD；定时入口与业务逻辑分离。

## 工具速查

| 场景 | 用法 |
|------|------|
| 对象判空/比较 | `Objects.isNull` / `nonNull` / `equals` |
| 字符串 | `StringUtils.hasText` / `isEmpty`，或 `StringUtil.isNotBlank` / `isEmpty` |
| 集合 | `CollUtil.isEmpty` / `isNotEmpty`；新建 `Lists.newArrayList()` |
| 空安全流 | `Optional.ofNullable(x).orElse(Lists.newArrayList()).stream()...Collectors.toList()` |
| JSON | `com.alibaba.fastjson2.JSON` |
| 日期 | `DateUtil.format` / `parse`；当前时间 `new Date()` |
| 断言 | `checkArgument(条件, "中文")` |
| 业务失败 | `throw new BusinessException("中文")` |
| 接口成功 | `Result.success(data)`（数据字段名 `content`） |
| 数据库条件 | `LambdaQueryWrapper` / `LambdaUpdateWrapper`；有效数据 `status=0`；单条 `last("limit 1")` |
| 分布式锁 | `tryLock(等待, 租约, MILLISECONDS)`，`finally` 中解锁 |

## 禁止

- `@Builder`、构造器注入
- 新代码用 `== null`、`Objects.requireNonNull`、`stream.toList()`
- 查询返回 `null` 列表；日志无 `[[ ]]` 或不序列化对象
- 接口层 / 定时入口塞重业务
- 出站调用直接抛业务异常给调用方（应吞异常并返回默认值）
- 硬编码缓存 key（用常量 + `String.format`）

## 索引（写代码前打开对应文件）

| 具体索引 | 说明 | 文档（必读） |
|----------|------|------|
| 定时任务入口 | 调度壳，只调业务 | [docs/agents/indexes/定时任务入口.md](docs/agents/indexes/定时任务入口.md) |
| 业务编排 | 多服务协作、锁、流程 | [docs/agents/indexes/业务编排.md](docs/agents/indexes/业务编排.md) |
| 后台编排 | 管理端 CRUD 组装 | [docs/agents/indexes/后台编排.md](docs/agents/indexes/后台编排.md) |
| 数据服务 | 单表查询更新 | [docs/agents/indexes/数据服务.md](docs/agents/indexes/数据服务.md) |
| 数据模型与 Mapper | DO / Mapper / 必要时 XML | [docs/agents/indexes/数据模型与 Mapper.md](docs/agents/indexes/数据模型与 Mapper.md) |
| 接口层 | Controller 薄封装 | [docs/agents/indexes/接口层.md](docs/agents/indexes/接口层.md) |
| 出站调用 | HTTP/RPC Client | [docs/agents/indexes/出站调用.md](docs/agents/indexes/出站调用.md) |
| 渠道适配 | 三方平台接入写法 | [docs/agents/indexes/渠道适配.md](docs/agents/indexes/渠道适配.md) |
| 过滤器与处理器 | Filter / Handler / Process | [docs/agents/indexes/过滤器与处理器.md](docs/agents/indexes/过滤器与处理器.md) |
| 缓存与锁 | Redis Key、Redisson | [docs/agents/indexes/缓存与锁.md](docs/agents/indexes/缓存与锁.md) |
| 入参出参模型 | Req / VO / DTO | [docs/agents/indexes/入参出参模型.md](docs/agents/indexes/入参出参模型.md) |
| 枚举与常量 | 枚举字段、常量类 | [docs/agents/indexes/枚举与常量.md](docs/agents/indexes/枚举与常量.md) |
| 配置类 | Properties 绑定 | [docs/agents/indexes/配置类.md](docs/agents/indexes/配置类.md) |
| 异常与返回体 | BusinessException、Result | [docs/agents/indexes/异常与返回体.md](docs/agents/indexes/异常与返回体.md) |
| 鉴权注解 | 签名 / 登录相关注解用法 | [docs/agents/indexes/鉴权注解.md](docs/agents/indexes/鉴权注解.md) |

---

新增风格约定时：能归入某一「具体索引」的放进对应 `docs/agents/indexes/*.md`；真正跨域的才改文首「原则 / 工具速查 / 禁止」。

## Run

```bash
# backend :8000
cd backend && set JAVA_HOME=D:\java\pro && mvn spring-boot:run

# frontend :5173 (proxies /api → 8000)
cd frontend && npm run dev
```

Default users: `admin` / `Admin@123`, `viewer` / `Viewer@123`.
