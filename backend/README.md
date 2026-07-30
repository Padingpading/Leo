# Leo Backend

Spring Boot 2.7 + JWT + JPA RBAC API（JDK 8），兼容前端 `/api/v1` 契约。

## Run

```bash
set JAVA_HOME=D:\java\pro
mvn spring-boot:run
```

Port: **8000**

Config: `src/main/resources/application.yml`（示例见 `application-example.yml`）

## Default accounts

| User | Password |
|---|---|
| admin | Admin@123 |
| viewer | Viewer@123 |
