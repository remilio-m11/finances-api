package org.example.demo.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "price")
public class PriceEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "prc_id", nullable = false)
    private Long id;

    @Column(name = "prc_price", nullable = false)
    private Double prcPrice;

    @Column(name = "prc_date", nullable = false)
    private LocalDate prcDate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ast_id", nullable = false)
    private AssetEntity ast;

}