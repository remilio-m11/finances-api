package org.example.demo.infrastructure.persistence.adapter;

import lombok.RequiredArgsConstructor;
import org.example.demo.domain.model.Portfolio;
import org.example.demo.domain.port.outbound.PortfolioPersistencePort;
import org.example.demo.infrastructure.persistence.entity.PortfolioEntity;
import org.example.demo.infrastructure.persistence.repository.PortfolioRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class PortfolioPersistenceAdapter implements PortfolioPersistencePort {

    private final PortfolioRepository portfolioRepository;

    @Override
    public Portfolio save(Portfolio portfolio) {
        PortfolioEntity entity = toEntity(portfolio);
        PortfolioEntity saved = portfolioRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<Portfolio> findByName(String name) {
        return portfolioRepository.findByPrtName(name)
                .map(this::toDomain);
    }

    private PortfolioEntity toEntity(Portfolio portfolio) {
        PortfolioEntity entity = new PortfolioEntity();
        entity.setPrtName(portfolio.getName());
        return entity;
    }

    private Portfolio toDomain(PortfolioEntity entity) {
        return new Portfolio(
                null, // startDate no está en la entidad
                entity.getPrtName(),
                null // holdingList se maneja por separado
        );
    }
}
