package com.smartinvest.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 技术指标实体
 */
@Entity
@Table(name = "technical_indicators",
    uniqueConstraints = @UniqueConstraint(name = "uk_symbol_date", columnNames = {"symbol", "trade_date"}),
    indexes = {
        @Index(name = "idx_stock_id", columnList = "stock_id"),
        @Index(name = "idx_trade_date", columnList = "trade_date")
    }
)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TechnicalIndicators {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "stock_id", nullable = false)
    private Long stockId;

    @Column(nullable = false, length = 20)
    private String symbol;

    @Column(name = "trade_date", nullable = false)
    private LocalDate tradeDate;

    // 均线指标
    @Column(precision = 10, scale = 3)
    private BigDecimal ma5;

    @Column(precision = 10, scale = 3)
    private BigDecimal ma10;

    @Column(precision = 10, scale = 3)
    private BigDecimal ma20;

    @Column(precision = 10, scale = 3)
    private BigDecimal ma60;

    // EMA指标
    @Column(precision = 10, scale = 3)
    private BigDecimal ema12;

    @Column(precision = 10, scale = 3)
    private BigDecimal ema26;

    // MACD指标
    @Column(name = "macd_dif", precision = 10, scale = 4)
    private BigDecimal macdDif;

    @Column(name = "macd_dea", precision = 10, scale = 4)
    private BigDecimal macdDea;

    @Column(name = "macd_bar", precision = 10, scale = 4)
    private BigDecimal macdBar;

    // RSI指标
    @Column(precision = 10, scale = 4)
    private BigDecimal rsi6;

    @Column(precision = 10, scale = 4)
    private BigDecimal rsi12;

    @Column(precision = 10, scale = 4)
    private BigDecimal rsi24;

    // KDJ指标
    @Column(name = "kdj_k", precision = 10, scale = 4)
    private BigDecimal kdjK;

    @Column(name = "kdj_d", precision = 10, scale = 4)
    private BigDecimal kdjD;

    @Column(name = "kdj_j", precision = 10, scale = 4)
    private BigDecimal kdjJ;

    // 布林带指标
    @Column(name = "boll_upper", precision = 10, scale = 3)
    private BigDecimal bollUpper;

    @Column(name = "boll_middle", precision = 10, scale = 3)
    private BigDecimal bollMiddle;

    @Column(name = "boll_lower", precision = 10, scale = 3)
    private BigDecimal bollLower;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
