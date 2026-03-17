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
 * 日K线数据实体
 */
@Entity
@Table(name = "kline_daily",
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
public class KlineDaily {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "stock_id", nullable = false)
    private Long stockId;

    @Column(nullable = false, length = 20)
    private String symbol;

    @Column(name = "trade_date", nullable = false)
    private LocalDate tradeDate;

    @Column(name = "open_price", nullable = false, precision = 10, scale = 3)
    private BigDecimal openPrice;

    @Column(name = "high_price", nullable = false, precision = 10, scale = 3)
    private BigDecimal highPrice;

    @Column(name = "low_price", nullable = false, precision = 10, scale = 3)
    private BigDecimal lowPrice;

    @Column(name = "close_price", nullable = false, precision = 10, scale = 3)
    private BigDecimal closePrice;

    @Column(name = "pre_close", precision = 10, scale = 3)
    private BigDecimal preClose;

    @Column(name = "change_amount", precision = 10, scale = 3)
    private BigDecimal changeAmount;

    @Column(name = "change_pct", precision = 10, scale = 4)
    private BigDecimal changePct;

    @Column
    private Long volume;

    @Column(precision = 20, scale = 2)
    private BigDecimal amount;

    @Column(name = "turnover_rate", precision = 10, scale = 4)
    private BigDecimal turnoverRate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
