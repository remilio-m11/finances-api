package org.example.demo.application.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.demo.domain.model.PortfolioMetrics;
import org.example.demo.domain.port.inbound.ControllerFinanceUseCase;
import org.example.demo.domain.port.inbound.PortfolioMetricsUseCase;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@RequestMapping("/api/v1")
@RequiredArgsConstructor
@RestController
public class Controller {

    private final ControllerFinanceUseCase financeUseCase;
    private final PortfolioMetricsUseCase portfolioMetricsUseCase;

    @GetMapping("/portfolio/metrics")
    public ResponseEntity<List<PortfolioMetrics>> getPortfolioMetrics(
            @RequestParam String portfolioName,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaInicio,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fechaFin) {
        
        log.info(" Métricas para portafolio '{}'",
                portfolioName);
        
        try {
            List<PortfolioMetrics> metrics = portfolioMetricsUseCase.getPortfolioMetrics(
                    portfolioName, fechaInicio, fechaFin);
            return ResponseEntity.ok(metrics);
        } catch (Exception e) {
            log.error("Error al obtener métricas del portafolio: {}", e.getMessage(), e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @PostMapping("/etl")
    public ResponseEntity<Void> inputDataEtl(MultipartFile file) {
        log.info("Procesando archivo ETL: {}", file.getOriginalFilename());
        financeUseCase.importExcel(file);
        return ResponseEntity.ok().build();
    }
}
