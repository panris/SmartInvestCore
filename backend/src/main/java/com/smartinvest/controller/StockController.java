package com.smartinvest.controller;

import com.smartinvest.dto.ApiResponse;
import com.smartinvest.dto.PredictionResponseDTO;
import com.smartinvest.entity.AnalysisReport;
import com.smartinvest.entity.KlineDaily;
import com.smartinvest.entity.PredictionResult;
import com.smartinvest.entity.StockInfo;
import com.smartinvest.repository.AnalysisReportRepository;
import com.smartinvest.repository.StockInfoRepository;
import com.smartinvest.service.PredictionService;
import com.smartinvest.service.StockDataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * 股票分析 API 控制器
 */
@Slf4j
@RestController
@RequestMapping("/stock")
@RequiredArgsConstructor
@Tag(name = "Stock Analysis", description = "股票分析相关API")
public class StockController {

    private final StockInfoRepository stockInfoRepository;
    private final StockDataService stockDataService;
    private final PredictionService predictionService;
    private final AnalysisReportRepository analysisReportRepository;

    @GetMapping("/list")
    @Operation(summary = "获取股票列表", description = "获取所有活跃的股票列表")
    public ApiResponse<List<StockInfo>> getStockList() {
        List<StockInfo> stocks = stockInfoRepository.findByStatus("ACTIVE");
        return ApiResponse.success(stocks);
    }

    @GetMapping("/{symbol}")
    @Operation(summary = "获取股票信息", description = "根据股票代码获取详细信息")
    public ApiResponse<StockInfo> getStockInfo(@PathVariable String symbol) {
        Optional<StockInfo> stock = stockInfoRepository.findBySymbol(symbol);
        return stock.map(ApiResponse::success)
                .orElse(ApiResponse.error(404, "Stock not found"));
    }

    @GetMapping("/{symbol}/kline")
    @Operation(summary = "获取K线数据", description = "获取指定股票的K线数据")
    public ApiResponse<List<KlineDaily>> getKlineData(
            @PathVariable String symbol,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        if (startDate == null) {
            startDate = LocalDate.now().minusDays(90);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        List<KlineDaily> klineData = stockDataService.getHistoricalKline(symbol, startDate, endDate);
        return ApiResponse.success(klineData);
    }

    @PostMapping("/{symbol}/fetch-data")
    @Operation(summary = "拉取股票数据", description = "从 Tushare 拉取最新的股票数据")
    public ApiResponse<String> fetchStockData(
            @PathVariable String symbol,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        if (startDate == null) {
            startDate = LocalDate.now().minusDays(365);
        }
        if (endDate == null) {
            endDate = LocalDate.now();
        }

        try {
            stockDataService.fetchAndSaveKlineData(symbol, startDate, endDate);
            stockDataService.calculateAndSaveTechnicalIndicators(symbol);
            return ApiResponse.success("Data fetching initiated for " + symbol);
        } catch (Exception e) {
            log.error("Error fetching data for {}", symbol, e);
            return ApiResponse.error("Failed to fetch data: " + e.getMessage());
        }
    }

    @PostMapping("/{symbol}/predict/lstm")
    @Operation(summary = "LSTM 预测", description = "使用 LSTM 模型预测股价")
    public ApiResponse<PredictionResponseDTO> predictWithLSTM(@PathVariable String symbol) {
        Optional<PredictionResponseDTO> result = predictionService.predictWithLSTM(symbol);
        return result.map(ApiResponse::success)
                .orElse(ApiResponse.error("Prediction failed"));
    }

    @PostMapping("/{symbol}/predict/prophet")
    @Operation(summary = "Prophet 预测", description = "使用 Prophet 模型预测股价")
    public ApiResponse<PredictionResponseDTO> predictWithProphet(@PathVariable String symbol) {
        Optional<PredictionResponseDTO> result = predictionService.predictWithProphet(symbol);
        return result.map(ApiResponse::success)
                .orElse(ApiResponse.error("Prediction failed"));
    }

    @GetMapping("/{symbol}/predictions")
    @Operation(summary = "获取预测结果", description = "获取指定股票的预测结果")
    public ApiResponse<List<PredictionResult>> getPredictions(
            @PathVariable String symbol,
            @RequestParam(required = false) String modelType) {

        List<PredictionResult> predictions;
        if (modelType != null) {
            predictions = predictionService.getPredictionResults(symbol, modelType);
        } else {
            predictions = predictionService.getPredictionResults(symbol, "LSTM");
        }

        return ApiResponse.success(predictions);
    }

    @GetMapping("/{symbol}/report/latest")
    @Operation(summary = "获取最新分析报告", description = "获取指定股票的最新分析报告")
    public ApiResponse<AnalysisReport> getLatestReport(@PathVariable String symbol) {
        Optional<AnalysisReport> report = analysisReportRepository
                .findFirstBySymbolOrderByReportDateDesc(symbol);

        return report.map(ApiResponse::success)
                .orElse(ApiResponse.error(404, "No report found"));
    }

    @GetMapping("/{symbol}/reports")
    @Operation(summary = "获取历史报告", description = "获取指定股票的所有历史报告")
    public ApiResponse<List<AnalysisReport>> getReports(@PathVariable String symbol) {
        List<AnalysisReport> reports = analysisReportRepository
                .findBySymbolOrderByReportDateDesc(symbol);
        return ApiResponse.success(reports);
    }
}
