# SmartInvest Core - Backend Service

Spring Boot 后端服务，负责业务逻辑、数据采集和任务调度。

## 功能模块

### 1. 数据采集 (ETL)
- 通过 Tushare API 定时拉取股票数据
- 自动清洗和前复权处理
- 计算技术指标 (MA, MACD, RSI, KDJ, Bollinger Bands)

### 2. 任务调度
- 每日 15:30 自动拉取交易数据
- 每日 16:00 执行预测分析
- 支持手动触发

### 3. 预测服务集成
- 调用 Python AI 服务进行 LSTM 预测
- 调用 Python AI 服务进行 Prophet 预测
- 保存预测结果到数据库

### 4. API 接口
- RESTful API 设计
- Swagger 文档自动生成
- 统一响应格式

## 技术栈

- **框架**: Spring Boot 3.2.0
- **数据库**: MySQL 8.0
- **缓存**: Redis
- **消息队列**: RabbitMQ
- **API 文档**: SpringDoc OpenAPI

## 快速开始

### 前置要求
- JDK 17+
- Maven 3.8+
- MySQL 8.0+
- Redis 6.0+

### 配置

编辑 `src/main/resources/application.yml`:

```yaml
# 数据库配置
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/smartinvest
    username: your_username
    password: your_password

# Tushare Token
tushare:
  token: YOUR_TUSHARE_TOKEN_HERE
```

### 启动服务

```bash
# 编译
mvn clean install

# 运行
mvn spring-boot:run

# 或者运行 JAR
java -jar target/smartinvest-core-1.0.0-SNAPSHOT.jar
```

### 访问

- **API 基础路径**: http://localhost:8080/api
- **Swagger UI**: http://localhost:8080/api/swagger-ui.html
- **Health Check**: http://localhost:8080/api/actuator/health

## API 文档

### 股票信息

#### 获取股票列表
```
GET /api/stock/list
```

#### 获取K线数据
```
GET /api/stock/{symbol}/kline?startDate=2024-01-01&endDate=2024-12-31
```

#### 拉取股票数据
```
POST /api/stock/{symbol}/fetch-data
```

### 预测

#### LSTM 预测
```
POST /api/stock/{symbol}/predict/lstm
```

#### Prophet 预测
```
POST /api/stock/{symbol}/predict/prophet
```

#### 获取预测结果
```
GET /api/stock/{symbol}/predictions?modelType=LSTM
```

### 分析报告

#### 获取最新报告
```
GET /api/stock/{symbol}/report/latest
```

## 数据库

初始化数据库：

```bash
mysql -u root -p < src/main/resources/db/schema.sql
```

## 定时任务

定时任务由 Spring Task Scheduler 管理：

- **数据拉取**: 周一至周五 15:30 (收盘后)
- **预测分析**: 周一至周五 16:00

可通过 `application.yml` 配置：

```yaml
scheduler:
  enabled: true
  data-fetch-cron: "0 30 15 * * MON-FRI"
  analysis-cron: "0 0 16 * * MON-FRI"
```

## 开发

### 项目结构

```
src/main/java/com/smartinvest/
├── client/         # 外部服务客户端
├── config/         # 配置类
├── controller/     # REST 控制器
├── dto/            # 数据传输对象
├── entity/         # 实体类
├── repository/     # 数据访问层
├── scheduler/      # 定时任务
├── service/        # 业务逻辑层
└── util/           # 工具类
```

### 日志

日志文件位置: `logs/smartinvest.log`

## 故障排查

### 常见问题

1. **Tushare API 调用失败**
   - 检查 token 是否正确
   - 检查 API 调用频率限制

2. **AI 服务连接失败**
   - 确保 AI 服务已启动
   - 检查 `ai-service.url` 配置

3. **定时任务未执行**
   - 检查 `scheduler.enabled` 配置
   - 查看日志确认任务状态

## License

MIT License
