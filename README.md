# SmartInvest Core (SIC)

智能股票分析引擎 - 基于时间序列算法的自动化股价预测与分析系统

## 项目架构

```
SmartInvestCore/
├── backend/          # Spring Boot 后端服务
│   └── Java业务逻辑、数据采集、任务调度
├── ai-service/       # Python FastAPI 算法服务
│   └── LSTM/Prophet 预测模型
├── docs/             # 项目文档
└── scripts/          # 部署和运维脚本
```

## 技术栈

### 后端服务
- **框架**: Spring Boot 3.x
- **数据库**: MySQL 8.0
- **缓存**: Redis
- **消息队列**: RabbitMQ
- **任务调度**: Spring Task Scheduler

### 算法服务
- **框架**: Python FastAPI
- **深度学习**: LSTM (TensorFlow/PyTorch)
- **统计预测**: Prophet
- **数据处理**: Pandas, NumPy
- **技术指标**: TA-Lib

### 数据源
- **主要**: Tushare Pro API
- **备选**: AkShare, Yahoo Finance

## 核心功能

### 1. 数据采集与预处理 (ETL)
- 定时抓取个股日K、周K及分钟级数据
- 停牌数据处理、前复权修复
- 自动计算技术指标 (MA, MACD, RSI, KDJ, Bollinger Bands)

### 2. 算法分析引擎
- **Prophet 模型**: 预测未来 30 天宏观趋势和季节性波动
- **LSTM 模型**: 基于 60-120 天滑动窗口预测次日开盘/收盘价
- **置信度评估**: 输出 RMSE/MAE 误差范围

### 3. 策略回测模块
- 历史数据模拟交易
- 计算预测准确率和模拟收益曲线
- GARCH 模型分析波动率风险

### 4. 自动化报告
- 可视化图表生成 (历史走势、预测曲线、支撑/压力位)
- 多维评价输出 (买入/持有/卖出建议)
- 微信/邮件推送

## 快速开始

### 环境要求
- JDK 17+
- Python 3.9+
- MySQL 8.0+
- Redis 6.0+
- Docker & Docker Compose (可选)

### 使用 Docker Compose 启动

```bash
# 启动所有服务
docker-compose up -d

# 查看日志
docker-compose logs -f

# 停止服务
docker-compose down
```

### 手动启动

#### 1. 启动后端服务

```bash
cd backend
mvn clean install
mvn spring-boot:run
```

#### 2. 启动算法服务

```bash
cd ai-service
pip install -r requirements.txt
uvicorn app.main:app --host 0.0.0.0 --port 8001 --reload
```

#### 3. 初始化数据库

```bash
mysql -u root -p < backend/src/main/resources/db/schema.sql
```

## 配置说明

### 后端配置 (application.yml)
- 数据库连接信息
- Redis 配置
- Tushare API Token
- 定时任务 Cron 表达式

### 算法服务配置
- 模型超参数
- 数据窗口大小
- 预测时间范围

## API 文档

### 后端 API
- Swagger UI: http://localhost:8080/swagger-ui.html

### 算法服务 API
- FastAPI Docs: http://localhost:8001/docs

## 业务流程

### 每日自动分析流程
1. **15:30** - 收盘后触发定时任务
2. 拉取当日最新交易数据
3. 调用 Prophet 模型分析长期趋势
4. 调用 LSTM 模型预测短期股价
5. 计算模型偏差和置信度
6. 生成分析报告
7. 推送通知到微信/邮件

## 非功能性要求

- **准确性**: 趋势方向预测准确率 ≥ 55%
- **可观测性**: 记录每次预测的输入输出，支持复盘
- **可扩展性**: 通过配置文件添加新股票，无需修改代码

## 开发指南

详见 [docs/development.md](docs/development.md)

## License

MIT License
