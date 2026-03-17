package com.smartinvest.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.smartinvest.client.TushareClient;
import com.smartinvest.entity.KlineDaily;
import com.smartinvest.entity.StockInfo;
import com.smartinvest.entity.TechnicalIndicators;
import com.smartinvest.repository.KlineDailyRepository;
import com.smartinvest.repository.StockInfoRepository;
import com.smartinvest.repository.TechnicalIndicatorsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 股票数据服务
 * 负责数据采集、清洗和技术指标计算
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class StockDataService {

    private final TushareClient tushareClient;
    private final StockInfoRepository stockInfoRepository;
    private final KlineDailyRepository klineDailyRepository;
    private final TechnicalIndicatorsRepository technicalIndicatorsRepository;

    /**
     * 获取并保存股票K线数据
     */
    @Transactional
    public void fetchAndSaveKlineData(String symbol, LocalDate startDate, LocalDate endDate) {
        log.info("Fetching kline data for symbol: {} from {} to {}", symbol, startDate, endDate);

        // 获取股票信息
        Optional<StockInfo> stockInfoOpt = stockInfoRepository.findBySymbol(symbol);
        if (stockInfoOpt.isEmpty()) {
            log.error("Stock not found: {}", symbol);
            return;
        }
        StockInfo stockInfo = stockInfoOpt.get();

        // 调用 Tushare API 获取数据
        tushareClient.getDailyKline(symbol, startDate, endDate)
                .subscribe(jsonData -> {
                    try {
                        parseAndSaveKlineData(stockInfo, jsonData);
                        log.info("Successfully saved kline data for {}", symbol);
                    } catch (Exception e) {
                        log.error("Error parsing kline data for {}", symbol, e);
                    }
                });
    }

    /**
     * 解析并保存K线数据
     */
    private void parseAndSaveKlineData(StockInfo stockInfo, JsonNode jsonData) {
        if (jsonData == null || !jsonData.has("data") || !jsonData.get("data").has("items")) {
            log.warn("No kline data returned for {}", stockInfo.getSymbol());
            return;
        }

        JsonNode items = jsonData.get("data").get("items");
        List<KlineDaily> klineList = new ArrayList<>();

        for (JsonNode item : items) {
            KlineDaily kline = KlineDaily.builder()
                    .stockId(stockInfo.getId())
                    .symbol(stockInfo.getSymbol())
                    .tradeDate(LocalDate.parse(item.get(1).asText()))
                    .openPrice(new BigDecimal(item.get(2).asText()))
                    .highPrice(new BigDecimal(item.get(3).asText()))
                    .lowPrice(new BigDecimal(item.get(4).asText()))
                    .closePrice(new BigDecimal(item.get(5).asText()))
                    .preClose(new BigDecimal(item.get(6).asText()))
                    .changeAmount(new BigDecimal(item.get(7).asText()))
                    .changePct(new BigDecimal(item.get(8).asText()))
                    .volume(item.get(9).asLong())
                    .amount(new BigDecimal(item.get(10).asText()))
                    .build();

            // 检查是否已存在
            if (!klineDailyRepository.existsBySymbolAndTradeDate(
                    kline.getSymbol(), kline.getTradeDate())) {
                klineList.add(kline);
            }
        }

        if (!klineList.isEmpty()) {
            klineDailyRepository.saveAll(klineList);
            log.info("Saved {} kline records for {}", klineList.size(), stockInfo.getSymbol());
        }
    }

    /**
     * 计算并保存技术指标
     */
    @Transactional
    public void calculateAndSaveTechnicalIndicators(String symbol) {
        log.info("Calculating technical indicators for {}", symbol);

        // 获取最近 120 天的 K 线数据用于计算指标
        List<KlineDaily> klineList = klineDailyRepository
                .findTop120BySymbolOrderByTradeDateDesc(symbol);

        if (klineList.isEmpty()) {
            log.warn("No kline data available for {}", symbol);
            return;
        }

        // 反转列表（从旧到新）
        List<KlineDaily> reversedList = new ArrayList<>(klineList);
        java.util.Collections.reverse(reversedList);

        Optional<StockInfo> stockInfoOpt = stockInfoRepository.findBySymbol(symbol);
        if (stockInfoOpt.isEmpty()) {
            return;
        }

        for (int i = 0; i < reversedList.size(); i++) {
            KlineDaily current = reversedList.get(i);

            TechnicalIndicators indicators = TechnicalIndicators.builder()
                    .stockId(stockInfoOpt.get().getId())
                    .symbol(symbol)
                    .tradeDate(current.getTradeDate())
                    .build();

            // 计算移动平均线
            if (i >= 4) {
                indicators.setMa5(calculateMA(reversedList, i, 5));
            }
            if (i >= 9) {
                indicators.setMa10(calculateMA(reversedList, i, 10));
            }
            if (i >= 19) {
                indicators.setMa20(calculateMA(reversedList, i, 20));
            }
            if (i >= 59) {
                indicators.setMa60(calculateMA(reversedList, i, 60));
            }

            // 计算 RSI
            if (i >= 13) {
                indicators.setRsi6(calculateRSI(reversedList, i, 6));
                indicators.setRsi12(calculateRSI(reversedList, i, 12));
            }
            if (i >= 23) {
                indicators.setRsi24(calculateRSI(reversedList, i, 24));
            }

            // 保存指标
            if (!technicalIndicatorsRepository.findBySymbolAndTradeDate(
                    symbol, current.getTradeDate()).isPresent()) {
                technicalIndicatorsRepository.save(indicators);
            }
        }

        log.info("Technical indicators calculated for {}", symbol);
    }

    /**
     * 计算移动平均线
     */
    private BigDecimal calculateMA(List<KlineDaily> klineList, int currentIndex, int period) {
        if (currentIndex < period - 1) {
            return null;
        }

        BigDecimal sum = BigDecimal.ZERO;
        for (int i = currentIndex - period + 1; i <= currentIndex; i++) {
            sum = sum.add(klineList.get(i).getClosePrice());
        }

        return sum.divide(BigDecimal.valueOf(period), 3, RoundingMode.HALF_UP);
    }

    /**
     * 计算 RSI (相对强弱指标)
     */
    private BigDecimal calculateRSI(List<KlineDaily> klineList, int currentIndex, int period) {
        if (currentIndex < period) {
            return null;
        }

        BigDecimal gainSum = BigDecimal.ZERO;
        BigDecimal lossSum = BigDecimal.ZERO;

        for (int i = currentIndex - period + 1; i <= currentIndex; i++) {
            BigDecimal change = klineList.get(i).getClosePrice()
                    .subtract(klineList.get(i - 1).getClosePrice());

            if (change.compareTo(BigDecimal.ZERO) > 0) {
                gainSum = gainSum.add(change);
            } else {
                lossSum = lossSum.add(change.abs());
            }
        }

        if (lossSum.compareTo(BigDecimal.ZERO) == 0) {
            return BigDecimal.valueOf(100);
        }

        BigDecimal rs = gainSum.divide(lossSum, 4, RoundingMode.HALF_UP);
        BigDecimal rsi = BigDecimal.valueOf(100)
                .subtract(BigDecimal.valueOf(100)
                        .divide(BigDecimal.ONE.add(rs), 4, RoundingMode.HALF_UP));

        return rsi;
    }

    /**
     * 获取最新的K线数据
     */
    public Optional<KlineDaily> getLatestKline(String symbol) {
        return klineDailyRepository.findFirstBySymbolOrderByTradeDateDesc(symbol);
    }

    /**
     * 获取历史K线数据
     */
    public List<KlineDaily> getHistoricalKline(String symbol, LocalDate startDate, LocalDate endDate) {
        return klineDailyRepository.findBySymbolAndDateRange(symbol, startDate, endDate);
    }
}
