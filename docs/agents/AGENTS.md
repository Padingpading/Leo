# AGENTS.md · 代码风格规范

写本仓库代码时遵守下文。只约束**风格与写法**，不绑定具体业务类名。

---

## 原则

## 工具速查

## 禁止

## 索引

| 具体索引 | 说明 | 文档 |
|----------|------|------|
| 定时任务入口 | 调度壳，只调业务 | [定时任务入口.md](./indexes/定时任务入口.md) |
| 业务编排 | 多服务协作、锁、流程 | [业务编排.md](./indexes/业务编排.md) |
| 后台编排 | 管理端 CRUD 组装 | [后台编排.md](./indexes/后台编排.md) |
| 数据服务 | 单表查询更新 | [数据服务.md](./indexes/数据服务.md) |
| 数据模型与Mapper | DO / Mapper / 必要时 XML | [数据模型与Mapper.md](./indexes/数据模型与Mapper.md) |
| 接口层 | Controller 薄封装 | [接口层.md](./indexes/接口层.md) |
| 出站调用 | HTTP/RPC Client | [出站调用.md](./indexes/出站调用.md) |
| 渠道适配 | 三方平台接入写法 | [渠道适配.md](./indexes/渠道适配.md) |
| 过滤器与处理器 | Filter / Handler / Process | [过滤器与处理器.md](./indexes/过滤器与处理器.md) |
| 缓存与锁 | Redis Key、Redisson | [缓存与锁.md](./indexes/缓存与锁.md) |
| 入参出参模型 | Req / VO / DTO | [入参出参模型.md](./indexes/入参出参模型.md) |
| 枚举与常量 | 枚举字段、常量类 | [枚举与常量.md](./indexes/枚举与常量.md) |
| 配置类 | Properties 绑定 | [配置类.md](./indexes/配置类.md) |
| 异常与返回体 | BusinessException、Result | [异常与返回体.md](./indexes/异常与返回体.md) |
| 鉴权注解 | 签名 / 登录相关注解用法 | [鉴权注解.md](./indexes/鉴权注解.md) |

---

新增风格约定时：能归入某一「具体索引」的放进去；真正跨域的才改文首「原则 / 工具速查 / 禁止」。
