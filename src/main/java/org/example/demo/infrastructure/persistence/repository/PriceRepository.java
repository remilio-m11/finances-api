package org.example.demo.infrastructure.persistence.repository;

import org.example.demo.infrastructure.persistence.entity.AssetEntity;
import org.example.demo.infrastructure.persistence.entity.PriceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface PriceRepository extends JpaRepository<PriceEntity, Long> {
    Optional<PriceEntity> findByAstAndPrcDate(AssetEntity ast, LocalDate prcDate);
    List<PriceEntity> findByPrcDateBetween(LocalDate startDate, LocalDate endDate);
    List<PriceEntity> findByAstAndPrcDateBetween(AssetEntity ast, LocalDate startDate, LocalDate endDate);
}
