-- SmartInvest Core Database Schema
-- MySQL 8.0+

CREATE DATABASE IF NOT EXISTS smartinvest CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE smartinvest;

-- =====================================================
-- 1. 股票基本信息表
-- =====================================================
CREATE TABLE IF NOT EXISTS stock_info (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    symbol VARCHAR(20) NOT NULL UNIQUE COMMENT '股票代码（如：000001.SZ）',
    name VARCHAR(100) NOT NULL COMMENT '股票名称',
    market VARCHAR(10) NOT NULL COMMENT '市场（SZ-深圳, SH-上海）',
    industry VARCHAR(50) COMMENT '所属行业',
    list_date DATE COMMENT '上市日期',
    status VARCHAR(20) DEFAULT 'ACTIVE' COMMENT '状态：ACTIVE-正常, DELISTED-退市',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    INDEX idx_symbol (symbol),
    INDEX idx_market (market),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='股票基本信息表';

-- =====================================================
-- 2. K线数据表（日线）
-- =====================================================
CREATE TABLE IF NOT EXISTS kline_daily (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    stock_id BIGINT NOT NULL COMMENT '股票ID',
    symbol VARCHAR(20) NOT NULL COMMENT '股票代码',
    trade_date DATE NOT NULL COMMENT '交易日期',
    open_price DECIMAL(10, 3) NOT NULL COMMENT '开盘价',
    high_price DECIMAL(10, 3) NOT NULL COMMENT '最高价',
    low_price DECIMAL(10, 3) NOT NULL COMMENT '最低价',
    close_price DECIMAL(10, 3) NOT NULL COMMENT '收盘价',
    pre_close DECIMAL(10, 3) COMMENT '前收盘价',
    change_amount DECIMAL(10, 3) COMMENT '涨跌额',
    change_pct DECIMAL(10, 4) COMMENT '涨跌幅(%)',
    volume BIGINT COMMENT '成交量（手）',
    amount DECIMAL(20, 2) COMMENT '成交额（元）',
    turnover_rate DECIMAL(10, 4) COMMENT '换手率(%)',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_symbol_date (symbol, trade_date),
    INDEX idx_stock_id (stock_id),
    INDEX idx_trade_date (trade_date),
    FOREIGN KEY (stock_id) REFERENCES stock_info(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='日K线数据表';

-- =====================================================
-- 3. 技术指标表
-- =====================================================
CREATE TABLE IF NOT EXISTS technical_indicators (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    stock_id BIGINT NOT NULL COMMENT '股票ID',
    symbol VARCHAR(20) NOT NULL COMMENT '股票代码',
    trade_date DATE NOT NULL COMMENT '交易日期',
    ma5 DECIMAL(10, 3) COMMENT '5日均线',
    ma10 DECIMAL(10, 3) COMMENT '10日均线',
    ma20 DECIMAL(10, 3) COMMENT '20日均线',
    ma60 DECIMAL(10, 3) COMMENT '60日均线',
    ema12 DECIMAL(10, 3) COMMENT '12日指数移动平均',
    ema26 DECIMAL(10, 3) COMMENT '26日指数移动平均',
    macd_dif DECIMAL(10, 4) COMMENT 'MACD DIF值',
    macd_dea DECIMAL(10, 4) COMMENT 'MACD DEA值',
    macd_bar DECIMAL(10, 4) COMMENT 'MACD柱状值',
    rsi6 DECIMAL(10, 4) COMMENT '6日RSI',
    rsi12 DECIMAL(10, 4) COMMENT '12日RSI',
    rsi24 DECIMAL(10, 4) COMMENT '24日RSI',
    kdj_k DECIMAL(10, 4) COMMENT 'KDJ-K值',
    kdj_d DECIMAL(10, 4) COMMENT 'KDJ-D值',
    kdj_j DECIMAL(10, 4) COMMENT 'KDJ-J值',
    boll_upper DECIMAL(10, 3) COMMENT '布林带上轨',
    boll_middle DECIMAL(10, 3) COMMENT '布林带中轨',
    boll_lower DECIMAL(10, 3) COMMENT '布林带下轨',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    UNIQUE KEY uk_symbol_date (symbol, trade_date),
    INDEX idx_stock_id (stock_id),
    INDEX idx_trade_date (trade_date),
    FOREIGN KEY (stock_id) REFERENCES stock_info(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='技术指标表';

-- =====================================================
-- 4. 预测结果表
-- =====================================================
CREATE TABLE IF NOT EXISTS prediction_result (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    stock_id BIGINT NOT NULL COMMENT '股票ID',
    symbol VARCHAR(20) NOT NULL COMMENT '股票代码',
    predict_date DATE NOT NULL COMMENT '预测日期',
    model_type VARCHAR(20) NOT NULL COMMENT '模型类型（LSTM, PROPHET）',
    predicted_open DECIMAL(10, 3) COMMENT '预测开盘价',
    predicted_close DECIMAL(10, 3) COMMENT '预测收盘价',
    predicted_high DECIMAL(10, 3) COMMENT '预测最高价',
    predicted_low DECIMAL(10, 3) COMMENT '预测最低价',
    confidence DECIMAL(5, 4) COMMENT '置信度',
    rmse DECIMAL(10, 4) COMMENT '均方根误差',
    mae DECIMAL(10, 4) COMMENT '平均绝对误差',
    trend VARCHAR(10) COMMENT '趋势（UP-上涨, DOWN-下跌, FLAT-震荡）',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_symbol (symbol),
    INDEX idx_predict_date (predict_date),
    INDEX idx_model_type (model_type),
    INDEX idx_stock_id (stock_id),
    FOREIGN KEY (stock_id) REFERENCES stock_info(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='预测结果表';

-- =====================================================
-- 5. 回测记录表
-- =====================================================
CREATE TABLE IF NOT EXISTS backtest_record (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    stock_id BIGINT NOT NULL COMMENT '股票ID',
    symbol VARCHAR(20) NOT NULL COMMENT '股票代码',
    start_date DATE NOT NULL COMMENT '回测开始日期',
    end_date DATE NOT NULL COMMENT '回测结束日期',
    model_type VARCHAR(20) NOT NULL COMMENT '模型类型',
    initial_capital DECIMAL(15, 2) COMMENT '初始资金',
    final_capital DECIMAL(15, 2) COMMENT '最终资金',
    total_return DECIMAL(10, 4) COMMENT '总收益率(%)',
    sharpe_ratio DECIMAL(10, 4) COMMENT '夏普比率',
    max_drawdown DECIMAL(10, 4) COMMENT '最大回撤(%)',
    win_rate DECIMAL(5, 4) COMMENT '胜率',
    total_trades INT COMMENT '总交易次数',
    accuracy DECIMAL(5, 4) COMMENT '预测准确率',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_symbol (symbol),
    INDEX idx_model_type (model_type),
    INDEX idx_stock_id (stock_id),
    FOREIGN KEY (stock_id) REFERENCES stock_info(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='回测记录表';

-- =====================================================
-- 6. 分析报告表
-- =====================================================
CREATE TABLE IF NOT EXISTS analysis_report (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    stock_id BIGINT NOT NULL COMMENT '股票ID',
    symbol VARCHAR(20) NOT NULL COMMENT '股票代码',
    report_date DATE NOT NULL COMMENT '报告日期',
    recommendation VARCHAR(20) NOT NULL COMMENT '建议（BUY-买入, HOLD-持有, SELL-卖出）',
    recommendation_reason TEXT COMMENT '建议理由',
    current_price DECIMAL(10, 3) COMMENT '当前价格',
    target_price DECIMAL(10, 3) COMMENT '目标价格',
    support_level DECIMAL(10, 3) COMMENT '支撑位',
    resistance_level DECIMAL(10, 3) COMMENT '压力位',
    risk_level VARCHAR(20) COMMENT '风险等级（LOW, MEDIUM, HIGH）',
    volatility DECIMAL(10, 4) COMMENT '波动率',
    report_content TEXT COMMENT '报告内容（JSON格式）',
    chart_url VARCHAR(500) COMMENT '图表URL',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_symbol (symbol),
    INDEX idx_report_date (report_date),
    INDEX idx_recommendation (recommendation),
    INDEX idx_stock_id (stock_id),
    FOREIGN KEY (stock_id) REFERENCES stock_info(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='分析报告表';

-- =====================================================
-- 7. 任务执行日志表
-- =====================================================
CREATE TABLE IF NOT EXISTS task_execution_log (
    id BIGINT AUTO_INCREMENT PRIMARY KEY COMMENT '主键ID',
    task_name VARCHAR(100) NOT NULL COMMENT '任务名称',
    task_type VARCHAR(50) NOT NULL COMMENT '任务类型（DATA_FETCH, ANALYSIS, BACKTEST）',
    status VARCHAR(20) NOT NULL COMMENT '状态（RUNNING, SUCCESS, FAILED）',
    start_time TIMESTAMP NOT NULL COMMENT '开始时间',
    end_time TIMESTAMP COMMENT '结束时间',
    duration_ms BIGINT COMMENT '执行时长（毫秒）',
    success_count INT DEFAULT 0 COMMENT '成功数量',
    failed_count INT DEFAULT 0 COMMENT '失败数量',
    error_message TEXT COMMENT '错误信息',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    INDEX idx_task_name (task_name),
    INDEX idx_status (status),
    INDEX idx_start_time (start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='任务执行日志表';

-- =====================================================
-- 初始化数据
-- =====================================================
-- 插入示例股票
INSERT INTO stock_info (symbol, name, market, industry, list_date, status) VALUES
('000001.SZ', '平安银行', 'SZ', '银行', '1991-04-03', 'ACTIVE'),
('600519.SH', '贵州茅台', 'SH', '白酒', '2001-08-27', 'ACTIVE'),
('000858.SZ', '五粮液', 'SZ', '白酒', '1998-04-27', 'ACTIVE')
ON DUPLICATE KEY UPDATE updated_at = CURRENT_TIMESTAMP;
