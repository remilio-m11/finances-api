package org.example.demo.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.demo.domain.model.Asset;
import org.example.demo.domain.model.Holding;
import org.example.demo.domain.model.PortfolioMetrics;
import org.example.demo.domain.port.outbound.AssetPersistencePort;
import org.example.demo.domain.port.outbound.PricePersistencePort;
import org.example.demo.infrastructure.persistence.entity.AssetEntity;
import org.example.demo.infrastructure.persistence.entity.HoldingEntity;
import org.example.demo.infrastructure.persistence.entity.PortfolioEntity;
import org.example.demo.infrastructure.persistence.entity.PriceEntity;
import org.example.demo.infrastructure.persistence.repository.HoldingRepository;
import org.example.demo.infrastructure.persistence.repository.PortfolioRepository;
import org.example.demo.infrastructure.persistence.repository.PriceRepository;
import org.example.demo.infrastructure.util.PortfolioCalculator;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PortfolioMetricsService {

    private final PortfolioRepository portfolioRepository;
    private final HoldingRepository holdingRepository;
    private final PriceRepository priceRepository;
    private final PricePersistencePort pricePersistencePort;
    private final PortfolioCalculator portfolioCalculator;

    @Transactional(readOnly = true)
    public List<PortfolioMetrics> calculatePortfolioMetrics(String portfolioName, LocalDate startDate, LocalDate endDate) {
        log.info("Calculando métricas para portafolio '{}' desde {} hasta {}", portfolioName, startDate, endDate);

        PortfolioEntity portfolioEntity = portfolioRepository.findByPrtName(portfolioName)
                .orElseThrow(() -> new RuntimeException("Portafolio no encontrado: " + portfolioName));

        List<HoldingEntity> holdings = holdingRepository.findByPrt(portfolioEntity);
        if (holdings.isEmpty()) {
            return Collections.emptyList();
        }

        List<PriceEntity> pricesInRange = priceRepository.findByPrcDateBetween(startDate, endDate);
        Set<LocalDate> dates = pricesInRange.stream()
                .map(PriceEntity::getPrcDate)
                .collect(Collectors.toCollection(TreeSet::new));

        if (dates.isEmpty()) {
            return Collections.emptyList();
        }

        List<PortfolioMetrics> metricsList = new ArrayList<>();

        for (LocalDate date : dates) {
            PortfolioMetrics metrics = calculateMetricsForDate(holdings, date);
            if (metrics != null) {
                metricsList.add(metrics);
            }
        }

        log.info("Calculadas métricas para {} fechas", metricsList.size());
        return metricsList;
    }

    private PortfolioMetrics calculateMetricsForDate(List<HoldingEntity> holdings, LocalDate date) {
        Map<String, BigDecimal> assetWeights = new HashMap<>();
        BigDecimal totalValue = BigDecimal.ZERO;

        Map<String, BigDecimal> assetValues = new HashMap<>();

        for (HoldingEntity holding : holdings) {
            AssetEntity assetEntity = holding.getAst();
            String assetName = assetEntity.getAstName();
            BigDecimal quantity = BigDecimal.valueOf(holding.getHldQuantity());

            Optional<org.example.demo.domain.model.Price> priceOpt =
                    pricePersistencePort.findByAssetNameAndDate(assetName, date);

            if (priceOpt.isEmpty()) {
                continue;
            }

            BigDecimal price = priceOpt.get().getPrice();
            BigDecimal assetValue = portfolioCalculator.calculateAssetValue(price, quantity);
            assetValues.put(assetName, assetValue);
            totalValue = totalValue.add(assetValue);
        }

        if (totalValue.compareTo(BigDecimal.ZERO) == 0) {
            return null;
        }

        for (Map.Entry<String, BigDecimal> entry : assetValues.entrySet()) {
            BigDecimal weight = portfolioCalculator.calculateWeight(entry.getValue(), totalValue);
            assetWeights.put(entry.getKey(), weight);
        }

        return new PortfolioMetrics(date, assetWeights, totalValue);
    }
}
