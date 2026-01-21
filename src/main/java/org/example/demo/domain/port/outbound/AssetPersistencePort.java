package org.example.demo.domain.port.outbound;

import org.example.demo.domain.model.Asset;

import java.util.Optional;

public interface AssetPersistencePort {
    Asset save(Asset asset);
    Optional<Asset> findByName(String name);
}
