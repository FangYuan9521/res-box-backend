# Resource Box Backend

Resource Box Backend is a backend service for a resource management and interaction platform based on Spring Boot, providing features such as resource publishing, content audit, and user interaction.

## Project Architecture

The project adopts a Maven multi-module architecture, containing the following core modules:

| Module | Description |
|------|------|
| res-box-api | API Interface Definition (DTO, VO, Service Interfaces) |
| res-box-audit | Content Audit Module (AI Audit, Sensitive Word Filtering) |
| res-box-common | Common Components (Utilities, Configuration, Exception Handling) |
| res-box-interaction | User Interaction Module (Comments, Favorites, History, Messages, Reports) |
| res-box-resource | Resource Management Module |
| res-box-starter | Startup Module (Main Application, Controllers, Interceptors) |
| res-box-user | User Management Module |

## Core Functions

### User Management
- User Registration, Login (Normal User/Administrator)
- JWT Token Authentication
- Role Permission Management
- User Muting, Nickname Reset

### Resource Management
- Resource CRUD Operations
- Category Management
- Resource Likes, View Count Statistics
- Favorite Functionality

### Content Audit
- AI Intelligent Audit (Based on Large Language Models)
- Sensitive Word Filtering (Based on Trie Tree Data Structure)
- Scheduled Synchronization of Sensitive Word Library
- Automatic Handling of Violation Content

### User Interaction
- Comment System (Supports Administrator Audit)
- Favorite Functionality
- Browse History
- In-site Messages
- Reporting and Complaints

### System Features
- Redis Cache & Rate Limiting (Sliding Window Algorithm)
- RabbitMQ Message Queue (Supports Dead Letter Queue DLQ)
- Unified Exception Handling
- API Latency Statistics and Alerts
- OSS Object Storage Integration

## Tech Stack

- **Framework**: Spring Boot 2.x
- **Database**: MyBatis Plus + MySQL
- **Cache**: Redis
- **Message Queue**: RabbitMQ
- **Object Storage**: Aliyun OSS
- **Security**: JWT + Spring Security (Annotation-based)

## Quick Start

### Environment Requirements
- JDK 1.8+
- Maven 3.6+
- MySQL 5.7+
- Redis
- RabbitMQ

### Configuration Instructions

Configure database, Redis, RabbitMQ, and other service connection information in `res-box-starter/src/main/resources/application.yml`.

### Build and Run

```bash
# Clone project
git clone https://gitee.com/liang-weijun-9527/res-box-backend.git

# Enter project directory
cd res-box-backend

# Compile project
mvn clean package -DskipTests

# Start service
java -jar res-box-starter/target/res-box-starter.jar
```

## API Interfaces

### User Interfaces
- `POST /api/user/register` - User Registration
- `POST /api/user/login` - User Login
- `POST /api/user/loginAdmin` - Administrator Login
- `GET /api/user/info` - Get User Information
- `PUT /api/user/update/nickname` - Update Nickname

### Resource Interfaces
- `GET /api/resource/list` - Get Resource List
- `GET /api/resource/get` - Get Resource Details
- `POST /api/resource/add` - Add Resource (Requires Administrator Permissions)
- `GET /api/resource/category/list` - Get Category List

### Interaction Interfaces
- `GET /api/interaction/history/list` - Browse History
- `GET /api/interaction/collect/list` - Favorite List
- `POST /api/interaction/comment` - Post Comment
- `POST /api/interaction/complaint/add` - Submit Report

### Audit Interfaces
- `POST /api/audit/banWord/add/string` - Add Sensitive Word (Requires Administrator Permissions)
- `GET /api/audit/aiReview/list` - AI Audit Records (Requires Administrator Permissions)

## Directory Structure

```
res-box-backend/
├── res-box-api/                  # API Definition Layer
│   ├── audit/                   # Audit Related
│   ├── dto/                     # Data Transfer Objects
│   ├── interaction/             # Interaction Related
│   ├── resource/                # Resource Related
│   ├── result/                  # Unified Response Result
│   └── user/                    # User Related
├── res-box-audit/               # Audit Service
├── res-box-common/              # Common Components
│   ├── config/                  # Configuration Classes
│   ├── constant/                # Constant Definitions
│   ├── utils/                   # Utility Classes
│   └── exception/               # Exception Handling
├── res-box-interaction/         # Interaction Service
├── res-box-resource/            # Resource Service
├── res-box-starter/             # Startup Module
│   ├── controller/              # Controllers
│   ├── interceptor/             # Interceptors
│   └── task/                    # Scheduled Tasks
└── res-box-user/                # User Service
```

## License

MIT License