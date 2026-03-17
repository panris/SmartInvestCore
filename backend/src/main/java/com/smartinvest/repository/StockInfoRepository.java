package com.smartinvest.repository;

import com.smartinvest.entity.StockInfo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * 股票信息 Repository
 */
@Repository
public interface StockInfoRepository extends JpaRepository<StockInfo, Long> {

    /**
     * 根据股票代码查询
     */
    Optional<StockInfo> findBySymbol(String symbol);

    /**
     * 查询所有活跃的股票
     */
    List<StockInfo> findByStatus(String status);

    /**
     * 根据市场查询
     */
    List<StockInfo> findByMarket(String market);

    /**
     * 检查股票代码是否存在
     */
    boolean existsBySymbol(String symbol);
}
