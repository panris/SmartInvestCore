# SmartInvest Core - 开发指南

## 快速开始

### 1. 获取 Tushare Token

1. 访问 [Tushare 官网](https://tushare.pro/)
2. 注册账号
3. 在个人中心获取 API Token
4. 配置到 `backend/src/main/resources/application.yml`:
   ```yaml
   tushare:
     token: YOUR_TOKEN_HERE
   ```

### 2. 启动项目

#### 方式一：使用启动脚本（推荐）

```bash
cd ~/SmartInvestCore
./scripts/start.sh
```

#### 方式二：使用 Docker Compose

```bash
cd ~/SmartInvestCore
docker-compose up -d
```

#### 方式三：手动启动

```bash
# 1. 启动 MySQL
# 2. 启动 Redis
# 3. 初始化数据库
mysql -u root -p < backend/src/main/resources/db/schema.sql

# 4. 启动 AI 服务
cd ai-service
python3 -m venv venv
source venv/bin/activate
pip install -r requirements.txt
uvicorn app.main:app --host 0.0.0.0 --port 8001 --reload

# 5. 启动后端（新终端）
cd backend
mvn spring-boot:run
```

### 3. 验证安装

访问以下地址验证服务是否正常：

- **Backend Health**: http://localhost:8080/api/actuator/health
- **Backend API Docs**: http://localhost:8080/api/swagger-ui.html
- **AI Service Health**: http://localhost:8001/health
- **AI Service Docs**: http://localhost:8001/docs

## 核心功能使用

### 1. 添加关注股票

编辑 `backend/src/main/resources/application.yml`:

```yaml
stock:
  default-symbols:
    - 000001.SZ  # 平安银行
    - 600519.SH  # 贵州茅台
    - 000858.SZ  # 五粮液
    - 601318.SH  # 中国平安
    # 添加更多...
```

或通过 SQL 直接插入：

```sql
INSERT INTO stock_info (symbol, name, market, industry, list_date, status)
VALUES ('601318.SH', '中国平安', 'SH', '保险', '2007-03-01', 'ACTIVE');
```

### 2. 拉取历史数据

#### API 方式

```bash
# 拉取单个股票数据
curl -X POST "http://localhost:8080/api/stock/000001.SZ/fetch-data?startDate=2023-01-01&endDate=2024-01-01"
```

#### 等待定时任务

系统会在每个交易日 15:30 自动拉取所有关注股票的最新数据。

### 3. 执行预测

#### LSTM 短期预测

```bash
curl -X POST "http://localhost:8080/api/stock/000001.SZ/predict/lstm" | jq
```

#### Prophet 长期预测

```bash
curl -X POST "http://localhost:8080/api/stock/000001.SZ/predict/prophet" | jq
```

### 4. 查看预测结果

```bash
# 查看 LSTM 预测结果
curl "http://localhost:8080/api/stock/000001.SZ/predictions?modelType=LSTM" | jq

# 查看 Prophet 预测结果
curl "http://localhost:8080/api/stock/000001.SZ/predictions?modelType=PROPHET" | jq
```

### 5. 查看分析报告

```bash
# 查看最新报告
curl "http://localhost:8080/api/stock/000001.SZ/report/latest" | jq

# 查看所有历史报告
curl "http://localhost:8080/api/stock/000001.SZ/reports" | jq
```

## 定时任务管理

### 查看任务执行日志

```sql
SELECT * FROM task_execution_log ORDER BY start_time DESC LIMIT 10;
```

### 手动触发任务

在 `StockAnalysisScheduler` 类中提供了手动触发方法：

```java
@Autowired
private StockAnalysisScheduler scheduler;

// 手动拉取数据
scheduler.manualFetchData();

// 手动执行分析
scheduler.manualRunAnalysis();
```

### 修改定时任务时间

编辑 `application.yml`:

```yaml
scheduler:
  enabled: true
  # 修改为你需要的时间
  data-fetch-cron: "0 30 15 * * MON-FRI"  # 周一至周五 15:30
  analysis-cron: "0 0 16 * * MON-FRI"      # 周一至周五 16:00
```

## 性能优化

### 1. 数据库优化

```sql
-- 添加索引
CREATE INDEX idx_kline_symbol_date ON kline_daily(symbol, trade_date);
CREATE INDEX idx_prediction_symbol_date ON prediction_result(symbol, predict_date);

-- 定期清理旧数据
DELETE FROM prediction_result WHERE created_at < DATE_SUB(NOW(), INTERVAL 3 MONTH);
```

### 2. Redis 缓存

系统已配置 Redis，可用于缓存：
- 股票列表
- K线数据
- 预测结果

### 3. 并发处理

修改定时任务使用线程池：

```java
@Configuration
@EnableAsync
public class AsyncConfig {
    @Bean
    public Executor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(5);
        executor.setMaxPoolSize(10);
        executor.setQueueCapacity(100);
        executor.initialize();
        return executor;
    }
}
```

## 扩展开发

### 添加新的技术指标

在 `StockDataService` 中添加计算方法：

```java
private BigDecimal calculateBollingerBands(List<KlineDaily> klineList, int currentIndex) {
    // 实现布林带计算逻辑
}
```

### 添加新的预测模型

1. 在 AI 服务中创建新模型：`app/models/new_model.py`
2. 实现 `train()`, `predict()`, `evaluate()` 方法
3. 在 `app/routers/predict.py` 添加路由
4. 在后端 `PredictionService` 中添加调用方法

### 添加通知功能

实现微信/邮件通知：

```java
@Service
public class NotificationService {
    public void sendWeChatNotification(String message) {
        // 实现微信通知
    }

    public void sendEmailNotification(String to, String subject, String content) {
        // 实现邮件通知
    }
}
```

## 监控和运维

### 日志查看

```bash
# 后端日志
tail -f backend/logs/smartinvest.log

# AI 服务日志
tail -f ai-service/logs/ai-service.log

# Docker 日志
docker-compose logs -f backend
docker-compose logs -f ai-service
```

### 健康检查

```bash
# 后端健康检查
curl http://localhost:8080/api/actuator/health

# AI 服务健康检查
curl http://localhost:8001/health

# 数据库连接
mysql -u sicuser -p smartinvest

# Redis 连接
redis-cli ping
```

### 性能监控

访问 Actuator 端点：

```bash
# 查看指标
curl http://localhost:8080/api/actuator/metrics

# 查看线程信息
curl http://localhost:8080/api/actuator/threaddump

# 查看堆信息
curl http://localhost:8080/api/actuator/heapdump
```

## 常见问题

### 1. Tushare API 限流

**问题**: 调用 Tushare API 频繁返回限流错误

**解决**:
- 在代码中添加延迟: `Thread.sleep(300)`
- 升级 Tushare 会员等级
- 使用缓存减少调用次数

### 2. LSTM 训练速度慢

**问题**: LSTM 模型训练时间过长

**解决**:
- 减少 epochs: `epochs=30`
- 减小 window_size: `window_size=30`
- 使用 GPU 加速
- 减少训练数据量

### 3. Prophet 预测不准确

**问题**: Prophet 模型预测结果偏差大

**解决**:
- 增加历史数据量（至少 180 天）
- 调整 `changepoint_prior_scale` 参数
- 添加节假日数据
- 使用 LSTM 进行短期预测

### 4. 内存溢出

**问题**: 后端服务 OOM 错误

**解决**:
```bash
# 增加 JVM 内存
export JAVA_OPTS="-Xms1024m -Xmx2048m"
java $JAVA_OPTS -jar app.jar
```

### 5. Docker 容器启动失败

**问题**: MySQL 容器无法启动

**解决**:
```bash
# 清理旧容器和卷
docker-compose down -v
docker system prune -a

# 重新启动
docker-compose up -d
```

## 生产部署

### 1. 环境变量配置

```bash
# .env 文件
DB_HOST=mysql-host
DB_PORT=3306
DB_NAME=smartinvest
DB_USER=sicuser
DB_PASSWORD=your_password

REDIS_HOST=redis-host
REDIS_PORT=6379

TUSHARE_TOKEN=your_token

AI_SERVICE_URL=http://ai-service:8001
```

### 2. 安全配置

- 使用 HTTPS
- 配置防火墙规则
- 定期更新依赖
- 使用密钥管理服务

### 3. 备份策略

```bash
# 数据库备份
mysqldump -u root -p smartinvest > backup_$(date +%Y%m%d).sql

# 自动备份脚本
0 2 * * * /usr/bin/mysqldump -u root -p smartinvest > /backup/smartinvest_$(date +\%Y\%m\%d).sql
```

## 技术支持

- **文档**: README.md 文件
- **API 文档**: Swagger UI / FastAPI Docs
- **问题反馈**: GitHub Issues

## License

MIT License
