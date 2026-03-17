package com.smartinvest.repository;

import com.smartinvest.entity.AnalysisReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * 分析报告 Repository
 */
@Repository
public interface AnalysisReportRepository extends JpaRepository<AnalysisReport, Long> {

    /**
     * 查询某股票的最新报告
     */
    Optional<AnalysisReport> findFirstBySymbolOrderByReportDateDesc(String symbol);

    /**
     * 查询某股票的所有报告
     */
    List<AnalysisReport> findBySymbolOrderByReportDateDesc(String symbol);

    /**
     * 查询某股票指定日期的报告
     */
    Optional<AnalysisReport> findBySymbolAndReportDate(String symbol, LocalDate reportDate);

    /**
     * 查询某个推荐类型的所有报告
     */
    List<AnalysisReport> findByRecommendationOrderByReportDateDesc(String recommendation);
}
