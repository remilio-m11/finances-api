package org.example.demo.domain.model;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
@AllArgsConstructor
public class Portfolio {

    private LocalDate startDate;
    private String name;
    private List<Holding> holdingList;
}
