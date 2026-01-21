package org.example.demo.domain.service;

import lombok.RequiredArgsConstructor;
import org.example.demo.domain.model.PortfolioMetrics;
import org.example.demo.domain.port.inbound.PortfolioMetricsUseCase;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PortfolioMetricsServiceImpl implements PortfolioMetricsUseCase {

    private final PortfolioMetricsService portfolioMetricsService;

    @Override
    public List<PortfolioMetrics> getPortfolioMetrics(String portfolioName, LocalDate startDate, LocalDate endDate) {
        return portfolioMetricsService.calculatePortfolioMetrics(portfolioName, startDate, endDate);
    }
}
