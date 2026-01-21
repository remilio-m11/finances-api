package org.example.demo.infrastructure.persistence.adapter;

import lombok.RequiredArgsConstructor;
import org.example.demo.domain.model.Asset;
import org.example.demo.domain.port.outbound.AssetPersistencePort;
import org.example.demo.infrastructure.persistence.entity.AssetEntity;
import org.example.demo.infrastructure.persistence.repository.AssetRepository;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@RequiredArgsConstructor
public class AssetPersistenceAdapter implements AssetPersistencePort {

    private final AssetRepository assetRepository;

    @Override
    public Asset save(Asset asset) {
        AssetEntity entity = toEntity(asset);
        AssetEntity saved = assetRepository.save(entity);
        return toDomain(saved);
    }

    @Override
    public Optional<Asset> findByName(String name) {
        return assetRepository.findByAstName(name)
                .map(this::toDomain);
    }

    private AssetEntity toEntity(Asset asset) {
        AssetEntity entity = new AssetEntity();
        entity.setAstName(asset.getAssetName());
        return entity;
    }

    private Asset toDomain(AssetEntity entity) {
        Asset asset = new Asset();
        asset.setAssetName(entity.getAstName());
        return asset;
    }
}
