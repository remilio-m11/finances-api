package org.example.demo.domain.port.outbound;

import org.example.demo.domain.model.Holding;

public interface HoldingPersistencePort {
    Holding save(Holding holding);
}
