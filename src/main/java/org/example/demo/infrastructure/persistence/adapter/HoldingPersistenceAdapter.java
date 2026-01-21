package org.example.demo.infrastructure.persistence.adapter;

import lombok.RequiredArgsConstructor;
import org.example.demo.domain.model.Asset;
import org.example.demo.domain.model.Holding;
import org.example.demo.domain.port.outbound.AssetPersistencePort;
import org.example.demo.domain.port.outbound.HoldingPersistencePort;
import org.example.demo.infrastructure.persistence.entity.AssetEntity;
import org.example.demo.infrastructure.persistence.entity.HoldingEntity;
import org.example.demo.infrastructure.persistence.entity.PortfolioEntity;
import org.example.demo.infrastructure.persistence.repository.AssetRepository;
import org.example.demo.infrastructure.persistence.repository.HoldingRepository;
import org.example.demo.infrastructure.persistence.repository.PortfolioRepository;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class HoldingPersistenceAdapter implements HoldingPersistencePort {

    private final HoldingRepository holdingRepository;
    private final AssetRepository assetRepository;
    private final PortfolioRepository portfolioRepository;
    private final AssetPersistenceAdapter assetPersistenceAdapter;

    @Override
    public Holding save(Holding holding) {
        Asset asset = assetPersistenceAdapter.findByName(holding.getAsset().getAssetName())
                .orElseGet(() -> assetPersistenceAdapter.save(holding.getAsset()));

        AssetEntity assetEntity = assetRepository.findByAstName(asset.getAssetName())
                .orElseThrow(() -> new RuntimeException("Asset no encontrado después de guardar"));

        HoldingEntity entity = new HoldingEntity();
        entity.setHldQuantity(holding.getQuantity().doubleValue());
        entity.setAst(assetEntity);

        HoldingEntity saved = holdingRepository.save(entity);
        return toDomain(saved, asset);
    }

    public HoldingEntity saveWithPortfolio(Holding holding, PortfolioEntity portfolioEntity) {
        Asset asset = assetPersistenceAdapter.findByName(holding.getAsset().getAssetName())
                .orElseGet(() -> assetPersistenceAdapter.save(holding.getAsset()));

        AssetEntity assetEntity = assetRepository.findByAstName(asset.getAssetName())
                .orElseThrow(() -> new RuntimeException("Asset no encontrado después de guardar"));

        HoldingEntity entity = new HoldingEntity();
        entity.setHldQuantity(holding.getQuantity().doubleValue());
        entity.setAst(assetEntity);
        entity.setPrt(portfolioEntity);

        return holdingRepository.save(entity);
    }

    private Holding toDomain(HoldingEntity entity, Asset asset) {
        Holding holding = new Holding();
        holding.setAsset(asset);
        holding.setQuantity(java.math.BigDecimal.valueOf(entity.getHldQuantity()));
        return holding;
    }
}
