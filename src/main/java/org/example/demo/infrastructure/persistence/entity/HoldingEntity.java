package org.example.demo.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "holding")
public class HoldingEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "hld_id", nullable = false)
    private Long id;

    @Column(name = "hld_quantity", nullable = false)
    private Double hldQuantity;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "prt_id", nullable = false)
    private PortfolioEntity prt;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ast_id", nullable = false)
    private AssetEntity ast;

}