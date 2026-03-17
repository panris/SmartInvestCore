package com.smartinvest;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * SmartInvest Core 主应用程序
 *
 * 功能：
 * - 自动化股票数据采集
 * - 时间序列算法预测
 * - 技术指标分析
 * - 策略回测
 * - 自动化报告生成
 */
@SpringBootApplication
@EnableScheduling
public class SmartInvestApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartInvestApplication.class, args);
        System.out.println("""

            ╔═══════════════════════════════════════════════╗
            ║   SmartInvest Core Started Successfully!    ║
            ║                                              ║
            ║   API Docs: http://localhost:8080/api/      ║
            ║             swagger-ui.html                 ║
            ║                                              ║
            ║   Actuator: http://localhost:8080/api/      ║
            ║             actuator/health                 ║
            ╚═══════════════════════════════════════════════╝
            """);
    }
}
