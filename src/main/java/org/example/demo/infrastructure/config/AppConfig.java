package org.example.demo.infrastructure.config;

import org.example.demo.application.controller.Controller;
import org.example.demo.domain.port.inbound.ControllerFinanceUseCase;
import org.example.demo.domain.port.inbound.PortfolioMetricsUseCase;
import org.example.demo.domain.service.ControllerFinance;
import org.example.demo.domain.service.ExcelImportService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AppConfig {

    @Bean
    public Controller controller(ControllerFinanceUseCase controllerFinanceUseCase, 
                                  PortfolioMetricsUseCase portfolioMetricsUseCase) {
        return new Controller(controllerFinanceUseCase, portfolioMetricsUseCase);
    }

    @Bean
    public ControllerFinance controllerFinance(ExcelImportService excelImportService) {
        return new ControllerFinance(excelImportService);
    }
}
