package com.smartinvest.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * 预测请求 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PredictionRequestDTO {
    /**
     * 股票代码
     */
    private String symbol;

    /**
     * 模型类型: LSTM, PROPHET
     */
    private String modelType;

    /**
     * 预测天数
     */
    private Integer days;

    /**
     * 历史数据（JSON格式的价格序列）
     */
    private List<Double> historicalPrices;

    /**
     * 历史交易量
     */
    private List<Long> historicalVolumes;

    /**
     * 技术指标数据
     */
    private List<TechnicalIndicatorData> indicators;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TechnicalIndicatorData {
        private Double ma5;
        private Double ma10;
        private Double ma20;
        private Double rsi;
        private Double macd;
    }
}
