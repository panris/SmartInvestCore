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
 * 分析报告实体
 */
@Entity
@Table(name = "analysis_report", indexes = {
    @Index(name = "idx_symbol", columnList = "symbol"),
    @Index(name = "idx_report_date", columnList = "report_date"),
    @Index(name = "idx_recommendation", columnList = "recommendation"),
    @Index(name = "idx_stock_id", columnList = "stock_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AnalysisReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "stock_id", nullable = false)
    private Long stockId;

    @Column(nullable = false, length = 20)
    private String symbol;

    @Column(name = "report_date", nullable = false)
    private LocalDate reportDate;

    @Column(nullable = false, length = 20)
    private String recommendation; // BUY, HOLD, SELL

    @Column(name = "recommendation_reason", columnDefinition = "TEXT")
    private String recommendationReason;

    @Column(name = "current_price", precision = 10, scale = 3)
    private BigDecimal currentPrice;

    @Column(name = "target_price", precision = 10, scale = 3)
    private BigDecimal targetPrice;

    @Column(name = "support_level", precision = 10, scale = 3)
    private BigDecimal supportLevel;

    @Column(name = "resistance_level", precision = 10, scale = 3)
    private BigDecimal resistanceLevel;

    @Column(name = "risk_level", length = 20)
    private String riskLevel; // LOW, MEDIUM, HIGH

    @Column(precision = 10, scale = 4)
    private BigDecimal volatility;

    @Column(name = "report_content", columnDefinition = "TEXT")
    private String reportContent; // JSON format

    @Column(name = "chart_url", length = 500)
    private String chartUrl;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
