# Leo

前后端分离的用户管理与 RBAC 权限控制项目。

- **后端**：Spring Boot 2.7 + Spring Security (JWT) + Spring Data JPA + MySQL（JDK 8）
- **前端**：Vue 3 + TypeScript + Pinia + Vue Router + Element Plus

## 架构

```text
backend/src/main/java/com/leo/admin
├── controller      # 路由层
├── dto             # 请求/响应 DTO
├── service         # 业务逻辑
├── repository      # Spring Data JPA
├── entity          # JPA 实体
├── security        # JWT、RBAC 权限注解
├── common          # 统一响应 / 分页
├── exception       # 业务异常与全局处理
└── config          # 配置、CORS、数据初始化

frontend/src
├── api             # 接口封装
├── stores          # Pinia 状态
├── router          # 路由与权限守卫
├── views           # 页面
├── layouts         # 布局
├── directives      # v-permission
└── types           # 类型定义
```

## 快速启动

### 1. 后端

需要 **JDK 8** + Maven。

```bash
cd backend
set JAVA_HOME=D:\java\pro
mvn spring-boot:run
```

服务地址：http://127.0.0.1:8000  
配置文件：`backend/src/main/resources/application.yml`

### 2. 前端

```bash
cd frontend
npm install
npm run dev
```

访问：http://127.0.0.1:5173（Vite 代理 `/api` → `:8000`）

## 默认账号

| 账号 | 密码 | 说明 |
|------|------|------|
| admin | Admin@123 | 超级管理员，拥有全部权限 |
| viewer | Viewer@123 | 只读账号，仅 list/read |

## 权限码

- `user:list` / `user:read` / `user:create` / `user:update` / `user:delete`
- `role:list` / `role:create` / `role:update` / `role:delete`
- `movie:list` / `movie:read` / `movie:create` / `movie:update` / `movie:delete`

## 主要 API

| Method | Path | 说明 |
|--------|------|------|
| POST | `/api/v1/auth/login` | 登录 |
| POST | `/api/v1/auth/logout` | 登出 |
| GET | `/api/v1/auth/me` | 当前用户 |
| GET/POST | `/api/v1/users` | 用户列表 / 创建 |
| GET/PUT/DELETE | `/api/v1/users/{id}` | 用户详情 / 更新 / 删除 |
| GET/POST | `/api/v1/roles` | 角色列表 / 创建 |
| PUT/DELETE | `/api/v1/roles/{id}` | 角色更新 / 删除 |
| GET | `/api/v1/roles/permissions` | 权限列表 |
| GET/POST | `/api/v1/movies` | 电影列表 / 创建 |
| GET/PUT/DELETE | `/api/v1/movies/{id}` | 电影详情 / 更新 / 删除 |

## 统一响应格式

```json
{
  "code": 0,
  "message": "ok",
  "data": {}
}
```
