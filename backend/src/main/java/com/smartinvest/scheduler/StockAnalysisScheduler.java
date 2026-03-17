package com.smartinvest.scheduler;

import com.smartinvest.entity.StockInfo;
import com.smartinvest.entity.TaskExecutionLog;
import com.smartinvest.repository.StockInfoRepository;
import com.smartinvest.repository.TaskExecutionLogRepository;
import com.smartinvest.service.PredictionService;
import com.smartinvest.service.StockDataService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 定时任务调度器
 * 负责自动执行数据采集和分析任务
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class StockAnalysisScheduler {

    private final StockInfoRepository stockInfoRepository;
    private final StockDataService stockDataService;
    private final PredictionService predictionService;
    private final TaskExecutionLogRepository taskExecutionLogRepository;

    @Value("${scheduler.enabled:true}")
    private Boolean schedulerEnabled;

    @Value("${stock.data.history-days:365}")
    private Integer historyDays;

    /**
     * 每个交易日 15:30 拉取最新数据
     * Cron: 0 30 15 * * MON-FRI
     */
    @Scheduled(cron = "${scheduler.data-fetch-cron:0 30 15 * * MON-FRI}")
    public void fetchDailyStockData() {
        if (!schedulerEnabled) {
            log.info("Scheduler is disabled, skipping data fetch");
            return;
        }

        log.info("Starting daily stock data fetch task");
        LocalDateTime startTime = LocalDateTime.now();

        TaskExecutionLog taskLog = TaskExecutionLog.builder()
                .taskName("Daily Data Fetch")
                .taskType("DATA_FETCH")
                .status("RUNNING")
                .startTime(startTime)
                .build();
        taskLog = taskExecutionLogRepository.save(taskLog);

        int successCount = 0;
        int failedCount = 0;
        StringBuilder errorMessages = new StringBuilder();

        try {
            // 获取所有活跃的股票
            List<StockInfo> activeStocks = stockInfoRepository.findByStatus("ACTIVE");
            log.info("Fetching data for {} active stocks", activeStocks.size());

            LocalDate endDate = LocalDate.now();
            LocalDate startDate = endDate.minusDays(30); // 获取最近30天数据

            for (StockInfo stock : activeStocks) {
                try {
                    log.info("Fetching data for {}", stock.getSymbol());
                    stockDataService.fetchAndSaveKlineData(stock.getSymbol(), startDate, endDate);
                    stockDataService.calculateAndSaveTechnicalIndicators(stock.getSymbol());
                    successCount++;

                    // 添加延迟避免API限流
                    Thread.sleep(300);
                } catch (Exception e) {
                    log.error("Failed to fetch data for {}", stock.getSymbol(), e);
                    failedCount++;
                    errorMessages.append(stock.getSymbol()).append(": ")
                            .append(e.getMessage()).append("; ");
                }
            }

            taskLog.setStatus("SUCCESS");
        } catch (Exception e) {
            log.error("Data fetch task failed", e);
            taskLog.setStatus("FAILED");
            taskLog.setErrorMessage(e.getMessage());
        } finally {
            LocalDateTime endTime = LocalDateTime.now();
            taskLog.setEndTime(endTime);
            taskLog.setDurationMs(java.time.Duration.between(startTime, endTime).toMillis());
            taskLog.setSuccessCount(successCount);
            taskLog.setFailedCount(failedCount);
            if (errorMessages.length() > 0) {
                taskLog.setErrorMessage(errorMessages.toString());
            }
            taskExecutionLogRepository.save(taskLog);

            log.info("Data fetch task completed. Success: {}, Failed: {}, Duration: {}ms",
                    successCount, failedCount, taskLog.getDurationMs());
        }
    }

    /**
     * 每个交易日 16:00 执行分析任务
     * Cron: 0 0 16 * * MON-FRI
     */
    @Scheduled(cron = "${scheduler.analysis-cron:0 0 16 * * MON-FRI}")
    public void runDailyAnalysis() {
        if (!schedulerEnabled) {
            log.info("Scheduler is disabled, skipping analysis");
            return;
        }

        log.info("Starting daily stock analysis task");
        LocalDateTime startTime = LocalDateTime.now();

        TaskExecutionLog taskLog = TaskExecutionLog.builder()
                .taskName("Daily Analysis")
                .taskType("ANALYSIS")
                .status("RUNNING")
                .startTime(startTime)
                .build();
        taskLog = taskExecutionLogRepository.save(taskLog);

        int successCount = 0;
        int failedCount = 0;
        StringBuilder errorMessages = new StringBuilder();

        try {
            // 获取所有活跃的股票
            List<StockInfo> activeStocks = stockInfoRepository.findByStatus("ACTIVE");
            log.info("Running analysis for {} active stocks", activeStocks.size());

            for (StockInfo stock : activeStocks) {
                try {
                    log.info("Analyzing stock: {}", stock.getSymbol());

                    // 执行 LSTM 预测
                    predictionService.predictWithLSTM(stock.getSymbol());

                    // 执行 Prophet 预测
                    predictionService.predictWithProphet(stock.getSymbol());

                    successCount++;

                    // 添加延迟避免服务过载
                    Thread.sleep(1000);
                } catch (Exception e) {
                    log.error("Failed to analyze {}", stock.getSymbol(), e);
                    failedCount++;
                    errorMessages.append(stock.getSymbol()).append(": ")
                            .append(e.getMessage()).append("; ");
                }
            }

            taskLog.setStatus("SUCCESS");
            log.info("Daily analysis completed successfully");
        } catch (Exception e) {
            log.error("Analysis task failed", e);
            taskLog.setStatus("FAILED");
            taskLog.setErrorMessage(e.getMessage());
        } finally {
            LocalDateTime endTime = LocalDateTime.now();
            taskLog.setEndTime(endTime);
            taskLog.setDurationMs(java.time.Duration.between(startTime, endTime).toMillis());
            taskLog.setSuccessCount(successCount);
            taskLog.setFailedCount(failedCount);
            if (errorMessages.length() > 0) {
                taskLog.setErrorMessage(errorMessages.toString());
            }
            taskExecutionLogRepository.save(taskLog);

            log.info("Analysis task completed. Success: {}, Failed: {}, Duration: {}ms",
                    successCount, failedCount, taskLog.getDurationMs());
        }
    }

    /**
     * 手动触发数据拉取（用于测试）
     */
    public void manualFetchData() {
        log.info("Manual data fetch triggered");
        fetchDailyStockData();
    }

    /**
     * 手动触发分析（用于测试）
     */
    public void manualRunAnalysis() {
        log.info("Manual analysis triggered");
        runDailyAnalysis();
    }
}
