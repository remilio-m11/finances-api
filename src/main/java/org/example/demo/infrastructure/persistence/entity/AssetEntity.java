package org.example.demo.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.LinkedHashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "asset")
public class AssetEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ast_id", nullable = false)
    private Long id;

    @Column(name = "ast_name", nullable = false, length = Integer.MAX_VALUE)
    private String astName;

    @OneToMany(mappedBy = "ast")
    private Set<HoldingEntity> holdingEntities = new LinkedHashSet<>();

    @OneToMany(mappedBy = "ast")
    private Set<PriceEntity> priceEntities = new LinkedHashSet<>();

}