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
 * 预测结果实体
 */
@Entity
@Table(name = "prediction_result", indexes = {
    @Index(name = "idx_symbol", columnList = "symbol"),
    @Index(name = "idx_predict_date", columnList = "predict_date"),
    @Index(name = "idx_model_type", columnList = "model_type"),
    @Index(name = "idx_stock_id", columnList = "stock_id")
})
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PredictionResult {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "stock_id", nullable = false)
    private Long stockId;

    @Column(nullable = false, length = 20)
    private String symbol;

    @Column(name = "predict_date", nullable = false)
    private LocalDate predictDate;

    @Column(name = "model_type", nullable = false, length = 20)
    private String modelType; // LSTM, PROPHET

    @Column(name = "predicted_open", precision = 10, scale = 3)
    private BigDecimal predictedOpen;

    @Column(name = "predicted_close", precision = 10, scale = 3)
    private BigDecimal predictedClose;

    @Column(name = "predicted_high", precision = 10, scale = 3)
    private BigDecimal predictedHigh;

    @Column(name = "predicted_low", precision = 10, scale = 3)
    private BigDecimal predictedLow;

    @Column(precision = 5, scale = 4)
    private BigDecimal confidence;

    @Column(precision = 10, scale = 4)
    private BigDecimal rmse;

    @Column(precision = 10, scale = 4)
    private BigDecimal mae;

    @Column(length = 10)
    private String trend; // UP, DOWN, FLAT

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
