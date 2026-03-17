package com.smartinvest.repository;

import com.smartinvest.entity.PredictionResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * 预测结果 Repository
 */
@Repository
public interface PredictionResultRepository extends JpaRepository<PredictionResult, Long> {

    /**
     * 查询某股票的最新预测结果
     */
    List<PredictionResult> findTop10BySymbolOrderByPredictDateDesc(String symbol);

    /**
     * 根据股票代码和模型类型查询
     */
    List<PredictionResult> findBySymbolAndModelTypeOrderByPredictDateDesc(String symbol, String modelType);

    /**
     * 查询某股票在指定日期的预测结果
     */
    List<PredictionResult> findBySymbolAndPredictDate(String symbol, LocalDate predictDate);

    /**
     * 查询某股票指定日期范围的预测结果
     */
    List<PredictionResult> findBySymbolAndPredictDateBetween(String symbol, LocalDate startDate, LocalDate endDate);
}
