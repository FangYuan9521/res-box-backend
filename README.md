# Resource Box Backend

Resource Box Backend 是一个基于 Spring Boot 的资源管理与交互平台后端服务，提供资源发布、内容审核、用户互动等功能。

## 项目架构

项目采用 Maven 多模块架构，包含以下核心模块：

| 模块 | 说明 |
|------|------|
| res-box-api | API 接口定义（DTO、VO、Service 接口） |
| res-box-audit | 内容审核模块（AI 审核、敏感词过滤） |
| res-box-common | 公共组件（工具类、配置、异常处理） |
| res-box-interaction | 用户交互模块（评论、收藏、历史、消息、举报） |
| res-box-resource | 资源管理模块 |
| res-box-starter | 启动模块（主应用、控制器、拦截器） |
| res-box-user | 用户管理模块 |

## 核心功能

### 用户管理
- 用户注册、登录（普通用户/管理员）
- JWT Token 认证
- 角色权限管理
- 用户禁言、昵称重置

### 资源管理
- 资源 CRUD 操作
- 分类管理
- 资源点赞、浏览量统计
- 收藏功能

### 内容审核
- AI 智能审核（基于大语言模型）
- 敏感词过滤（基于 Trie 树数据结构）
- 定时同步敏感词库
- 违规内容自动处理

### 用户交互
- 评论系统（支持管理员审核）
- 收藏功能
- 浏览历史
- 站内消息
- 举报投诉

### 系统特性
- Redis 缓存与限流（滑动窗口算法）
- RabbitMQ 消息队列（支持死信队列 DLQ）
- 统一异常处理
- 接口耗时统计与告警
- OSS 对象存储集成

## 技术栈

- **框架**: Spring Boot 2.x
- **数据库**: MyBatis Plus + MySQL
- **缓存**: Redis
- **消息队列**: RabbitMQ
- **对象存储**: 阿里云 OSS
- **安全**: JWT + Spring Security（注解方式）

## 快速开始

### 环境要求
- JDK 1.8+
- Maven 3.6+
- MySQL 5.7+
- Redis
- RabbitMQ

### 配置说明

在 `res-box-starter/src/main/resources/application.yml` 中配置数据库、Redis、RabbitMQ 等服务连接信息。

### 构建运行

```bash
# 克隆项目
git clone https://gitee.com/liang-weijun-9527/res-box-backend.git

# 进入项目目录
cd res-box-backend

# 编译项目
mvn clean package -DskipTests

# 启动服务
java -jar res-box-starter/target/res-box-starter.jar
```

## API 接口

### 用户接口
- `POST /api/user/register` - 用户注册
- `POST /api/user/login` - 用户登录
- `POST /api/user/loginAdmin` - 管理员登录
- `GET /api/user/info` - 获取用户信息
- `PUT /api/user/update/nickname` - 修改昵称

### 资源接口
- `GET /api/resource/list` - 获取资源列表
- `GET /api/resource/get` - 获取资源详情
- `POST /api/resource/add` - 添加资源（需管理员权限）
- `GET /api/resource/category/list` - 获取分类列表

### 交互接口
- `GET /api/interaction/history/list` - 浏览历史
- `GET /api/interaction/collect/list` - 收藏列表
- `POST /api/interaction/comment` - 发表评论
- `POST /api/interaction/complaint/add` - 提交举报

### 审核接口
- `POST /api/audit/banWord/add/string` - 添加敏感词（需管理员权限）
- `GET /api/audit/aiReview/list` - AI 审核记录（需管理员权限）

## 目录结构

```
res-box-backend/
├── res-box-api/                  # API 定义层
│   ├── audit/                   # 审核相关
│   ├── dto/                     # 数据传输对象
│   ├── interaction/             # 交互相关
│   ├── resource/                # 资源相关
│   ├── result/                  # 统一响应结果
│   └── user/                    # 用户相关
├── res-box-audit/               # 审核服务
├── res-box-common/              # 公共组件
│   ├── config/                  # 配置类
│   ├── constant/                # 常量定义
│   ├── utils/                   # 工具类
│   └── exception/               # 异常处理
├── res-box-interaction/         # 交互服务
├── res-box-resource/            # 资源服务
├── res-box-starter/             # 启动模块
│   ├── controller/              # 控制器
│   ├── interceptor/             # 拦截器
│   └── task/                    # 定时任务
└── res-box-user/                # 用户服务
```

## 许可证

MIT License