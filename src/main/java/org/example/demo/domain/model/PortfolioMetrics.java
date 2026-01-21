package org.example.demo.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class PortfolioMetrics {
    private LocalDate date;
    private Map<String, BigDecimal> assetWeights;
    private BigDecimal totalValue;
}
