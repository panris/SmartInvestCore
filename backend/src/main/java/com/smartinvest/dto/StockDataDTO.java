package com.smartinvest.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 股票数据 DTO
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StockDataDTO {
    private String symbol;
    private String name;
    private LocalDate tradeDate;
    private BigDecimal openPrice;
    private BigDecimal highPrice;
    private BigDecimal lowPrice;
    private BigDecimal closePrice;
    private BigDecimal changeAmount;
    private BigDecimal changePct;
    private Long volume;
    private BigDecimal amount;
}
