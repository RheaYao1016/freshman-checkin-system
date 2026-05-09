# Freshman Check-in System

智慧迎新系统 — Spring Boot 后端 + Vue 3 前端前后端分离项目。

## 项目结构

```
freshman-checkin-system/
├── backend/                    # Spring Boot 后端（JDK 17 + MyBatis-Plus）
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/freshman/checkin/
│       │   ├── common/         # 统一响应 Result、状态码 ResultCode
│       │   ├── config/         # JWT配置、MyBatis-Plus配置、上传配置、WebMVC配置
│       │   ├── constant/       # 常量定义（CheckinStepConstants、RoleConstants等）
│       │   ├── controller/     # REST控制器（Auth/Student/Counselor/Admin/Test）
│       │   ├── dto/            # 数据传输对象（请求体）
│       │   ├── entity/         # 实体类（ORM映射，20张表）
│       │   ├── exception/      # 业务异常 + 全局异常处理器
│       │   ├── interceptor/    # JWT拦截器（URI前缀角色校验）
│       │   ├── mapper/         # MyBatis-Plus Mapper接口
│       │   ├── service/        # 业务接口 + 实现
│       │   ├── util/           # 工具类（JwtUtil、MaskUtil、CurrentUserUtil）
│       │   └── vo/             # 视图对象（响应体）
│       ├── main/resources/
│       │   ├── application.yml # 项目配置（MySQL/JWT/文件上传）
│       │   └── mapper/         # MyBatis XML映射文件
│       └── test/               # 单元测试
├── frontend/                   # Vue 3 + Vite 前端
│   ├── package.json
│   ├── vite.config.js
│   └── src/
│       ├── api/                # Axios API 封装
│       ├── components/         # 公共组件
│       ├── router/             # 路由配置（含角色守卫）
│       ├── utils/              # 工具函数
│       └── views/              # 页面视图
│           ├── auth/           # 登录/激活
│           ├── student/        # 学生端
│           ├── counselor/      # 辅导员端
│           └── admin/          # 管理员端
├── docker/
│   └── init.sql                # 数据库初始化脚本（20张表 + 演示数据）
├── scripts/                    # SQL迁移脚本 + 文档生成工具
└── docker-compose.yml          # MySQL 8.0 容器配置
```

## 快速启动

### 1. 启动数据库

```bash
docker-compose up -d
```

### 2. 启动后端

```bash
cd backend
mvn spring-boot:run
```

### 3. 启动前端

```bash
cd frontend
npm install
npm run dev
```

### 4. 访问系统

前端：http://localhost:5173

后端API：http://localhost:8080

## 预置账号

| 角色 | 用户名 | 密码 |
|------|--------|------|
| 管理员 | admin | 123456 |
| 辅导员 | counsellor1 | 123456 |
| 学生 | stu1 | 123456 |

## 技术栈

| 层 | 技术 | 版本 |
|---|------|------|
| 前端 | Vue 3 + Element Plus + Axios + ECharts | — |
| 后端 | Spring Boot + MyBatis-Plus + JWT | 2.7.18 |
| 数据库 | MySQL 8.0（Docker） | 8.0 |
| 工具 | JDK 17 + Maven + Node.js 18+ | — |
