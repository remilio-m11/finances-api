package org.example.demo.infrastructure.persistence.adapter;

import lombok.RequiredArgsConstructor;
import org.example.demo.domain.model.Asset;
import org.example.demo.domain.model.Price;
import org.example.demo.domain.port.outbound.PricePersistencePort;
import org.example.demo.infrastructure.persistence.entity.AssetEntity;
import org.example.demo.infrastructure.persistence.entity.PriceEntity;
import org.example.demo.infrastructure.persistence.repository.AssetRepository;
import org.example.demo.infrastructure.persistence.repository.PriceRepository;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Optional;

@Component
@RequiredArgsConstructor
public class PricePersistenceAdapter implements PricePersistencePort {

    private final PriceRepository priceRepository;
    private final AssetRepository assetRepository;
    private final AssetPersistenceAdapter assetPersistenceAdapter;

    @Override
    public Price save(Price price) {
        Asset asset = assetPersistenceAdapter.findByName(price.getAsset().getAssetName())
                .orElseGet(() -> assetPersistenceAdapter.save(price.getAsset()));

        AssetEntity assetEntity = assetRepository.findByAstName(asset.getAssetName())
                .orElseThrow(() -> new RuntimeException("Asset no encontrado después de guardar"));

        Optional<PriceEntity> existingPrice = priceRepository.findByAstAndPrcDate(assetEntity, price.getStartDate());
        if (existingPrice.isPresent()) {
            PriceEntity entity = existingPrice.get();
            entity.setPrcPrice(price.getPrice().doubleValue());
            PriceEntity saved = priceRepository.save(entity);
            return toDomain(saved, asset);
        }

        PriceEntity entity = new PriceEntity();
        entity.setPrcPrice(price.getPrice().doubleValue());
        entity.setPrcDate(price.getStartDate());
        entity.setAst(assetEntity);

        PriceEntity saved = priceRepository.save(entity);
        return toDomain(saved, asset);
    }

    @Override
    public Optional<Price> findByAssetNameAndDate(String assetName, LocalDate date) {
        Optional<AssetEntity> assetEntity = assetRepository.findByAstName(assetName);
        if (assetEntity.isEmpty()) {
            return Optional.empty();
        }
        
        return priceRepository.findByAstAndPrcDate(assetEntity.get(), date)
                .map(entity -> {
                    Asset asset = new Asset();
                    asset.setAssetName(assetName);
                    return toDomain(entity, asset);
                });
    }

    private Price toDomain(PriceEntity entity, Asset asset) {
        Price price = new Price();
        price.setStartDate(entity.getPrcDate());
        price.setPrice(java.math.BigDecimal.valueOf(entity.getPrcPrice()));
        price.setAsset(asset);
        return price;
    }
}
