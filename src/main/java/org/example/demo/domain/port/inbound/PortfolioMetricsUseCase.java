package org.example.demo.domain.port.inbound;

import org.example.demo.domain.model.PortfolioMetrics;

import java.time.LocalDate;
import java.util.List;

public interface PortfolioMetricsUseCase {
    List<PortfolioMetrics> getPortfolioMetrics(String portfolioName, LocalDate startDate, LocalDate endDate);
}
