package org.example.demo.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.util.LinkedHashSet;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "portfolio")
public class PortfolioEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "prt_id", nullable = false)
    private Long id;

    @Column(name = "prt_name", nullable = false, length = Integer.MAX_VALUE)
    private String prtName;

    @OneToMany(mappedBy = "prt")
    private Set<HoldingEntity> holdingEntities = new LinkedHashSet<>();

}