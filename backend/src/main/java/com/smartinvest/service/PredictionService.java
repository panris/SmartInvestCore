package com.smartinvest.service;

import com.smartinvest.client.AiServiceClient;
import com.smartinvest.dto.PredictionRequestDTO;
import com.smartinvest.dto.PredictionResponseDTO;
import com.smartinvest.entity.KlineDaily;
import com.smartinvest.entity.PredictionResult;
import com.smartinvest.entity.StockInfo;
import com.smartinvest.entity.TechnicalIndicators;
import com.smartinvest.repository.KlineDailyRepository;
import com.smartinvest.repository.PredictionResultRepository;
import com.smartinvest.repository.StockInfoRepository;
import com.smartinvest.repository.TechnicalIndicatorsRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 预测服务
 * 负责调用 AI 服务进行股价预测
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PredictionService {

    private final AiServiceClient aiServiceClient;
    private final StockInfoRepository stockInfoRepository;
    private final KlineDailyRepository klineDailyRepository;
    private final TechnicalIndicatorsRepository technicalIndicatorsRepository;
    private final PredictionResultRepository predictionResultRepository;

    @Value("${stock.prediction.lstm-window:60}")
    private Integer lstmWindow;

    @Value("${stock.prediction.prophet-days:30}")
    private Integer prophetDays;

    /**
     * 使用 LSTM 模型预测
     */
    @Transactional
    public Optional<PredictionResponseDTO> predictWithLSTM(String symbol) {
        log.info("Starting LSTM prediction for {}", symbol);

        // 获取股票信息
        Optional<StockInfo> stockInfoOpt = stockInfoRepository.findBySymbol(symbol);
        if (stockInfoOpt.isEmpty()) {
            log.error("Stock not found: {}", symbol);
            return Optional.empty();
        }
        StockInfo stockInfo = stockInfoOpt.get();

        // 获取历史K线数据
        List<KlineDaily> klineList = klineDailyRepository
                .findTop120BySymbolOrderByTradeDateDesc(symbol);

        if (klineList.size() < lstmWindow) {
            log.error("Insufficient historical data for {}: {} days", symbol, klineList.size());
            return Optional.empty();
        }

        // 反转列表
        List<KlineDaily> reversedList = new ArrayList<>(klineList);
        java.util.Collections.reverse(reversedList);

        // 准备请求数据
        PredictionRequestDTO request = buildPredictionRequest(
                symbol, "LSTM", reversedList, lstmWindow);

        // 调用 AI 服务
        return aiServiceClient.predictWithLSTM(request)
                .map(response -> {
                    // 保存预测结果
                    savePredictionResults(stockInfo, response, "LSTM");
                    return response;
                })
                .blockOptional();
    }

    /**
     * 使用 Prophet 模型预测
     */
    @Transactional
    public Optional<PredictionResponseDTO> predictWithProphet(String symbol) {
        log.info("Starting Prophet prediction for {}", symbol);

        Optional<StockInfo> stockInfoOpt = stockInfoRepository.findBySymbol(symbol);
        if (stockInfoOpt.isEmpty()) {
            log.error("Stock not found: {}", symbol);
            return Optional.empty();
        }
        StockInfo stockInfo = stockInfoOpt.get();

        // 获取历史数据（Prophet 需要更多数据）
        LocalDate endDate = LocalDate.now();
        LocalDate startDate = endDate.minusDays(365);

        List<KlineDaily> klineList = klineDailyRepository
                .findBySymbolAndDateRange(symbol, startDate, endDate);

        if (klineList.isEmpty()) {
            log.error("No historical data for {}", symbol);
            return Optional.empty();
        }

        // 准备请求数据
        PredictionRequestDTO request = buildPredictionRequest(
                symbol, "PROPHET", klineList, prophetDays);

        // 调用 AI 服务
        return aiServiceClient.predictWithProphet(request)
                .map(response -> {
                    // 保存预测结果
                    savePredictionResults(stockInfo, response, "PROPHET");
                    return response;
                })
                .blockOptional();
    }

    /**
     * 构建预测请求
     */
    private PredictionRequestDTO buildPredictionRequest(String symbol, String modelType,
                                                        List<KlineDaily> klineList, Integer days) {
        // 提取收盘价序列
        List<Double> prices = klineList.stream()
                .map(k -> k.getClosePrice().doubleValue())
                .collect(Collectors.toList());

        // 提取成交量序列
        List<Long> volumes = klineList.stream()
                .map(KlineDaily::getVolume)
                .collect(Collectors.toList());

        // 获取技术指标
        List<PredictionRequestDTO.TechnicalIndicatorData> indicators = new ArrayList<>();
        for (KlineDaily kline : klineList) {
            Optional<TechnicalIndicators> techOpt = technicalIndicatorsRepository
                    .findBySymbolAndTradeDate(symbol, kline.getTradeDate());

            PredictionRequestDTO.TechnicalIndicatorData indicator = techOpt
                    .map(tech -> PredictionRequestDTO.TechnicalIndicatorData.builder()
                            .ma5(tech.getMa5() != null ? tech.getMa5().doubleValue() : null)
                            .ma10(tech.getMa10() != null ? tech.getMa10().doubleValue() : null)
                            .ma20(tech.getMa20() != null ? tech.getMa20().doubleValue() : null)
                            .rsi(tech.getRsi12() != null ? tech.getRsi12().doubleValue() : null)
                            .macd(tech.getMacdDif() != null ? tech.getMacdDif().doubleValue() : null)
                            .build())
                    .orElse(PredictionRequestDTO.TechnicalIndicatorData.builder().build());

            indicators.add(indicator);
        }

        return PredictionRequestDTO.builder()
                .symbol(symbol)
                .modelType(modelType)
                .days(days)
                .historicalPrices(prices)
                .historicalVolumes(volumes)
                .indicators(indicators)
                .build();
    }

    /**
     * 保存预测结果
     */
    private void savePredictionResults(StockInfo stockInfo, PredictionResponseDTO response,
                                      String modelType) {
        for (PredictionResponseDTO.PredictionData prediction : response.getPredictions()) {
            PredictionResult result = PredictionResult.builder()
                    .stockId(stockInfo.getId())
                    .symbol(stockInfo.getSymbol())
                    .predictDate(LocalDate.parse(prediction.getDate()))
                    .modelType(modelType)
                    .predictedOpen(prediction.getPredictedOpen())
                    .predictedClose(prediction.getPredictedClose())
                    .predictedHigh(prediction.getPredictedHigh())
                    .predictedLow(prediction.getPredictedLow())
                    .confidence(response.getConfidence())
                    .rmse(response.getMetrics() != null ? response.getMetrics().getRmse() : null)
                    .mae(response.getMetrics() != null ? response.getMetrics().getMae() : null)
                    .trend(response.getTrend())
                    .build();

            predictionResultRepository.save(result);
        }

        log.info("Saved {} prediction results for {}", response.getPredictions().size(),
                stockInfo.getSymbol());
    }

    /**
     * 获取预测结果
     */
    public List<PredictionResult> getPredictionResults(String symbol, String modelType) {
        return predictionResultRepository.findBySymbolAndModelTypeOrderByPredictDateDesc(
                symbol, modelType);
    }
}
