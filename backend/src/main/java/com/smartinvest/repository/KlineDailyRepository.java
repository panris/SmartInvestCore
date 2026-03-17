package com.smartinvest.repository;

import com.smartinvest.entity.KlineDaily;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * K线数据 Repository
 */
@Repository
public interface KlineDailyRepository extends JpaRepository<KlineDaily, Long> {

    /**
     * 根据股票代码查询最新的 N 条K线数据
     */
    List<KlineDaily> findTop120BySymbolOrderByTradeDateDesc(String symbol);

    /**
     * 根据股票代码和日期范围查询
     */
    @Query("SELECT k FROM KlineDaily k WHERE k.symbol = :symbol " +
           "AND k.tradeDate BETWEEN :startDate AND :endDate ORDER BY k.tradeDate ASC")
    List<KlineDaily> findBySymbolAndDateRange(@Param("symbol") String symbol,
                                               @Param("startDate") LocalDate startDate,
                                               @Param("endDate") LocalDate endDate);

    /**
     * 查询某股票最新的K线数据
     */
    Optional<KlineDaily> findFirstBySymbolOrderByTradeDateDesc(String symbol);

    /**
     * 查询某股票指定日期的K线数据
     */
    Optional<KlineDaily> findBySymbolAndTradeDate(String symbol, LocalDate tradeDate);

    /**
     * 检查某股票在指定日期是否有数据
     */
    boolean existsBySymbolAndTradeDate(String symbol, LocalDate tradeDate);
}
