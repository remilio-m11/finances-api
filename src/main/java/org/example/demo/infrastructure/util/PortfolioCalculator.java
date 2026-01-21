package org.example.demo.infrastructure.util;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;

@Component
@Slf4j
public class PortfolioCalculator {

    public BigDecimal calculateInitialQuantity(BigDecimal weight, BigDecimal portfolioValue, BigDecimal assetPrice) {
        if (weight == null || weight.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El peso del activo debe ser mayor que cero");
        }
        
        if (portfolioValue == null || portfolioValue.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El valor del portafolio debe ser mayor que cero");
        }
        
        if (assetPrice == null || assetPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio del activo debe ser mayor que cero");
        }
        
        BigDecimal numerator = weight.multiply(portfolioValue);
        BigDecimal quantity = numerator.divide(assetPrice, 8, RoundingMode.HALF_UP);

        return quantity;
    }
    
    public BigDecimal calculateAssetValue(BigDecimal price, BigDecimal quantity) {
        if (price == null || price.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El precio del activo debe ser mayor que cero");
        }

        if (quantity == null || quantity.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("La cantidad debe ser mayor que cero");
        }

        return price.multiply(quantity);
    }
    
    public BigDecimal calculateWeight(BigDecimal assetValue, BigDecimal portfolioValue) {
        if (assetValue == null || assetValue.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El valor del activo debe ser mayor que cero");
        }
        
        if (portfolioValue == null || portfolioValue.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("El valor del portafolio debe ser mayor que cero");
        }
        
        return assetValue.divide(portfolioValue, 4, RoundingMode.HALF_UP);
    }
}
