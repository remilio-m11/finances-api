package org.example.demo.domain.model;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class Holding {

    private Asset asset;
    private BigDecimal quantity; // Usar BigDecimal para precisión en cálculos financieros
}
