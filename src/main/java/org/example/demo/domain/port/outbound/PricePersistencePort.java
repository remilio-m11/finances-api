package org.example.demo.domain.port.outbound;

import org.example.demo.domain.model.Price;

import java.time.LocalDate;
import java.util.Optional;

public interface PricePersistencePort {
    Price save(Price price);
    Optional<Price> findByAssetNameAndDate(String assetName, LocalDate date);
}
