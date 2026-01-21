package org.example.demo.domain.model;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

@Data
public class Price {

    private LocalDate startDate;
    private BigDecimal price;
    private Asset asset; // Relación con AssetEntity para el ETL

}
