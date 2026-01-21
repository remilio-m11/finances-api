package org.example.demo.domain.port.outbound;

import org.example.demo.domain.model.Portfolio;

import java.util.Optional;

public interface PortfolioPersistencePort {
    Portfolio save(Portfolio portfolio);
    Optional<Portfolio> findByName(String name);
}
