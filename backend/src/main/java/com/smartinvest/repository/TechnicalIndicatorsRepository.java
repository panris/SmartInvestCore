package com.smartinvest.repository;

import com.smartinvest.entity.TechnicalIndicators;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * 技术指标 Repository
 */
@Repository
public interface TechnicalIndicatorsRepository extends JpaRepository<TechnicalIndicators, Long> {

    /**
     * 查询某股票指定日期范围的技术指标
     */
    List<TechnicalIndicators> findBySymbolAndTradeDateBetweenOrderByTradeDateAsc(
        String symbol, LocalDate startDate, LocalDate endDate);

    /**
     * 查询某股票最新的技术指标
     */
    Optional<TechnicalIndicators> findFirstBySymbolOrderByTradeDateDesc(String symbol);

    /**
     * 查询某股票指定日期的技术指标
     */
    Optional<TechnicalIndicators> findBySymbolAndTradeDate(String symbol, LocalDate tradeDate);
}
