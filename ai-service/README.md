# SmartInvest AI Service

Python FastAPI 算法服务，提供基于深度学习和统计模型的股价预测功能。

## 功能特性

### 1. LSTM 预测模型
- 基于 PyTorch 实现的 LSTM 神经网络
- 使用 60-120 天滑动窗口进行训练
- 适合短期股价预测（1-7天）
- 自动特征归一化和数据预处理

### 2. Prophet 预测模型
- Facebook Prophet 统计模型
- 捕捉趋势和季节性变化
- 适合中长期预测（7-90天）
- 自动识别节假日效应

### 3. 模型评估
- RMSE (均方根误差)
- MAE (平均绝对误差)
- MAPE (平均绝对百分比误差)
- R² Score (决定系数)

## 技术栈

- **框架**: FastAPI 0.109+
- **深度学习**: PyTorch 2.2+
- **统计模型**: Prophet 1.1+
- **数据处理**: NumPy, Pandas, Scikit-learn
- **服务器**: Uvicorn

## 快速开始

### 前置要求
- Python 3.9+
- pip

### 安装依赖

```bash
pip install -r requirements.txt
```

**注意**: 如果安装 TA-Lib 失败，可以跳过或使用 pandas-ta 替代。

### 启动服务

```bash
# 开发模式
uvicorn app.main:app --reload --host 0.0.0.0 --port 8001

# 生产模式
uvicorn app.main:app --host 0.0.0.0 --port 8001 --workers 4
```

### 访问

- **API 基础路径**: http://localhost:8001
- **API 文档**: http://localhost:8001/docs
- **ReDoc**: http://localhost:8001/redoc
- **Health Check**: http://localhost:8001/health

## API 接口

### LSTM 预测

```bash
POST /api/v1/predict/lstm
Content-Type: application/json

{
  "symbol": "000001.SZ",
  "model_type": "LSTM",
  "days": 1,
  "historical_prices": [10.5, 10.6, 10.7, ...],
  "historical_volumes": [1000000, 1100000, ...],
  "indicators": [
    {
      "ma5": 10.5,
      "ma10": 10.4,
      "ma20": 10.3,
      "rsi": 55.5,
      "macd": 0.05
    }
  ]
}
```

响应示例：

```json
{
  "symbol": "000001.SZ",
  "model_type": "LSTM",
  "predictions": [
    {
      "date": "2024-01-15",
      "predicted_open": 10.75,
      "predicted_close": 10.80,
      "predicted_high": 10.85,
      "predicted_low": 10.70
    }
  ],
  "metrics": {
    "rmse": 0.15,
    "mae": 0.12,
    "mape": 1.2,
    "r2_score": 0.85
  },
  "trend": "UP",
  "confidence": 0.85
}
```

### Prophet 预测

```bash
POST /api/v1/predict/prophet
Content-Type: application/json

{
  "symbol": "600519.SH",
  "model_type": "PROPHET",
  "days": 30,
  "historical_prices": [1800, 1805, 1810, ...]
}
```

### 模型状态

```bash
GET /api/v1/models/status
```

## 模型说明

### LSTM 模型架构

```
Input Layer (1)
    ↓
LSTM Layer 1 (50 units)
    ↓
Dropout (0.2)
    ↓
LSTM Layer 2 (50 units)
    ↓
Dense Layer (1)
    ↓
Output (Predicted Price)
```

**超参数**:
- Window Size: 60 days
- Hidden Size: 50
- Num Layers: 2
- Learning Rate: 0.001
- Epochs: 50
- Batch Size: 32

### Prophet 模型配置

```python
Prophet(
    yearly_seasonality=True,
    weekly_seasonality=True,
    daily_seasonality=False,
    changepoint_prior_scale=0.05,
    seasonality_prior_scale=10.0,
    interval_width=0.95
)
```

**特性**:
- 自动检测趋势变化点
- 月度季节性分析
- 95% 置信区间
- 假期效应建模

## 性能优化

### GPU 加速

LSTM 模型自动检测并使用 GPU（如果可用）:

```python
device = torch.device('cuda' if torch.cuda.is_available() else 'cpu')
```

### 批处理

支持批量预测请求处理，建议使用异步调用。

### 缓存

可以集成 Redis 缓存预测结果：

```bash
# 环境变量
REDIS_HOST=localhost
REDIS_PORT=6379
```

## 开发

### 项目结构

```
app/
├── __init__.py
├── main.py           # FastAPI 主应用
├── models/           # 机器学习模型
│   ├── lstm_model.py
│   └── prophet_model.py
├── routers/          # API 路由
│   └── predict.py
├── services/         # 业务逻辑
└── utils/            # 工具函数
```

### 测试

```bash
# 运行测试
pytest

# 测试覆盖率
pytest --cov=app tests/
```

### 添加新模型

1. 在 `app/models/` 创建模型文件
2. 实现 `train()`, `predict()`, `evaluate()` 方法
3. 在 `app/routers/predict.py` 添加路由
4. 更新 API 文档

## 模型训练建议

### LSTM
- **最小数据量**: 60 个交易日
- **推荐数据量**: 120+ 个交易日
- **预测范围**: 1-30 天
- **更新频率**: 每日重新训练

### Prophet
- **最小数据量**: 30 个交易日
- **推荐数据量**: 365+ 个交易日
- **预测范围**: 7-90 天
- **更新频率**: 每周重新训练

## 故障排查

### 常见问题

1. **TA-Lib 安装失败**
   ```bash
   # MacOS
   brew install ta-lib

   # Ubuntu
   sudo apt-get install ta-lib

   # 或使用替代方案
   pip install pandas-ta
   ```

2. **PyTorch CUDA 不可用**
   ```bash
   # 检查 CUDA 版本
   python -c "import torch; print(torch.cuda.is_available())"

   # 重新安装对应版本
   pip install torch torchvision torchaudio --index-url https://download.pytorch.org/whl/cu118
   ```

3. **内存不足**
   - 减小 batch_size
   - 减少 epochs
   - 使用更小的 window_size

## License

MIT License
