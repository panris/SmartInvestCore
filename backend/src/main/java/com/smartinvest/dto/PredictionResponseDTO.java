package com.smartinvest.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 预测响应 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PredictionResponseDTO {
    /**
     * 股票代码
     */
    private String symbol;

    /**
     * 模型类型
     */
    private String modelType;

    /**
     * 预测数据列表
     */
    private List<PredictionData> predictions;

    /**
     * 模型评估指标
     */
    private ModelMetrics metrics;

    /**
     * 趋势判断
     */
    private String trend; // UP, DOWN, FLAT

    /**
     * 置信度
     */
    private BigDecimal confidence;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PredictionData {
        private String date;
        private BigDecimal predictedOpen;
        private BigDecimal predictedClose;
        private BigDecimal predictedHigh;
        private BigDecimal predictedLow;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ModelMetrics {
        private BigDecimal rmse;
        private BigDecimal mae;
        private BigDecimal mape;
        private BigDecimal r2Score;
    }
}
