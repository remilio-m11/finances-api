package org.example.demo.infrastructure.persistence.repository;

import org.example.demo.infrastructure.persistence.entity.HoldingEntity;
import org.example.demo.infrastructure.persistence.entity.PortfolioEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface HoldingRepository extends JpaRepository<HoldingEntity, Long> {
    List<HoldingEntity> findByPrt(PortfolioEntity portfolio);
}
