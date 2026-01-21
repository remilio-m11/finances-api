package org.example.demo.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.usermodel.DateUtil;
import org.example.demo.domain.model.Asset;
import org.example.demo.domain.model.Holding;
import org.example.demo.domain.model.Portfolio;
import org.example.demo.domain.model.Price;
import org.example.demo.domain.port.outbound.AssetPersistencePort;
import org.example.demo.domain.port.outbound.HoldingPersistencePort;
import org.example.demo.domain.port.outbound.PortfolioPersistencePort;
import org.example.demo.domain.port.outbound.PricePersistencePort;
import org.example.demo.infrastructure.persistence.adapter.HoldingPersistenceAdapter;
import org.example.demo.infrastructure.persistence.entity.PortfolioEntity;
import org.example.demo.infrastructure.persistence.repository.PortfolioRepository;
import org.example.demo.infrastructure.util.PortfolioCalculator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.orm.jpa.EntityManagerFactoryUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.Optional;
import java.util.Set;
import java.util.HashSet;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class ExcelImportService {

    private final AssetPersistencePort assetPersistencePort;
    private final PortfolioPersistencePort portfolioPersistencePort;
    private final HoldingPersistencePort holdingPersistencePort;
    private final PricePersistencePort pricePersistencePort;
    private final HoldingPersistenceAdapter holdingPersistenceAdapter;
    private final PortfolioRepository portfolioRepository;
    private final PortfolioCalculator portfolioCalculator;
    
    @PersistenceContext
    private EntityManager entityManager;
    
    private static final LocalDate INITIAL_DATE = LocalDate.of(2022, 2, 15);
    
    @Value("${portfolio.initial-value:1000000}")
    private BigDecimal initialPortfolioValue;

    @Transactional
    public void loadDataFromExcel(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("El archivo no puede estar vacío");
        }

        if (!isExcelFile(file)) {
            throw new IllegalArgumentException("El archivo debe ser un archivo Excel (.xlsx o .xls)");
        }

        try {
            log.info("Iniciando proceso ETL para cargar datos desde archivo: {}", file.getOriginalFilename());
            
            InputStream inputStream = file.getInputStream();
            Workbook workbook = WorkbookFactory.create(inputStream);
            
            validAssetsFromWeights.clear();
            
            Sheet preciosSheet = workbook.getSheet("Precios");
            if (preciosSheet != null) {
                log.info("Procesando hoja 'Precios' (primero para tener precios disponibles)");
                processPreciosSheet(preciosSheet);
            } else {
                log.warn("No se encontró la hoja 'Precios'");
            }
            
            Sheet weightsSheet = workbook.getSheet("Weights");
            if (weightsSheet != null) {
                log.info("Procesando hoja 'Weights' (después de Precios para calcular cantidades)");
                processWeightsSheet(weightsSheet);
            } else {
                log.warn("No se encontró la hoja 'Weights'");
            }
            
            workbook.close();
            inputStream.close();
            
            log.info("Proceso ETL completado exitosamente. Archivo procesado: {}", file.getOriginalFilename());
            
        } catch (Exception e) {
            log.error("Error en el proceso ETL para el archivo {}: {}", file.getOriginalFilename(), e.getMessage(), e);
            throw new RuntimeException("Error al cargar datos desde Excel: " + e.getMessage(), e);
        }
    }
    
    private void processWeightsSheet(Sheet sheet) {
        Map<String, PortfolioEntity> portfolioCache = new HashMap<>();
        Set<String> validAssets = new HashSet<>();
        
        int headerRowIndex = findHeaderRow(sheet);
        if (headerRowIndex < 0) {
            log.warn("No se encontró fila de encabezados en la hoja Weights");
            return;
        }
        
        Row headerRow = sheet.getRow(headerRowIndex);
        Map<String, Integer> columnMap = new HashMap<>();
        
        for (Cell cell : headerRow) {
            if (cell != null) {
                String headerName = getCellValueAsString(headerRow, cell.getColumnIndex());
                if (headerName != null) {
                    String lowerName = headerName.trim().toLowerCase();
                    if (lowerName.equals("activos") || lowerName.equals("activo")) {
                        columnMap.put("asset", cell.getColumnIndex());
                        log.debug("Columna 'activos' encontrada en índice: {}", cell.getColumnIndex());
                    } else if (lowerName.contains("portafolio") || lowerName.contains("portfolio")) {
                        if (lowerName.contains("1") || cell.getColumnIndex() == 2) {
                            columnMap.put("portfolio1", cell.getColumnIndex());
                            log.debug("Columna Portafolio 1 encontrada en índice: {}", cell.getColumnIndex());
                        } else if (lowerName.contains("2") || cell.getColumnIndex() == 3) {
                            columnMap.put("portfolio2", cell.getColumnIndex());
                            log.debug("Columna Portafolio 2 encontrada en índice: {}", cell.getColumnIndex());
                        }
                    }
                }
            }
        }
        
        if (!columnMap.containsKey("asset")) {
            columnMap.put("asset", 1);
        }
        if (!columnMap.containsKey("portfolio1") && sheet.getRow(headerRowIndex).getLastCellNum() > 2) {
            columnMap.put("portfolio1", 2);
        }
        if (!columnMap.containsKey("portfolio2") && sheet.getRow(headerRowIndex).getLastCellNum() > 3) {
            columnMap.put("portfolio2", 3);
        }
        
        for (int i = headerRowIndex + 1; i <= sheet.getLastRowNum(); i++) {
            Row row = sheet.getRow(i);
            if (row == null || isEmptyRow(row)) {
                continue;
            }
            
            try {
                String assetName = getCellValueAsString(row, columnMap.get("asset"));
                if (assetName == null || assetName.trim().isEmpty()) {
                    continue;
                }
                
                assetName = assetName.trim();
                validAssets.add(assetName);
                
                Asset asset = new Asset();
                asset.setAssetName(assetName);
                Asset savedAsset = assetPersistencePort.findByName(assetName)
                        .orElseGet(() -> assetPersistencePort.save(asset));
                
                if (columnMap.containsKey("portfolio1")) {
                    BigDecimal weight1 = getCellValueAsBigDecimal(row, columnMap.get("portfolio1"));
                    if (weight1 != null && weight1.compareTo(BigDecimal.ZERO) > 0) {
                        processPortfolioWeight("Portafolio 1", savedAsset, weight1, portfolioCache);
                    }
                }
                
                if (columnMap.containsKey("portfolio2")) {
                    BigDecimal weight2 = getCellValueAsBigDecimal(row, columnMap.get("portfolio2"));
                    if (weight2 != null && weight2.compareTo(BigDecimal.ZERO) > 0) {
                        processPortfolioWeight("Portafolio 2", savedAsset, weight2, portfolioCache);
                    }
                }
            } catch (Exception e) {
                log.error("Error procesando fila {} de Weights: {}", i + 1, e.getMessage(), e);
            }
        }
        
        log.info("Activos encontrados en hoja Weights: {}", validAssets.size());
        this.validAssetsFromWeights = validAssets;
    }
    
    private Set<String> validAssetsFromWeights = new HashSet<>();
    
    private void processPortfolioWeight(String portfolioName, Asset asset, BigDecimal weight, Map<String, PortfolioEntity> portfolioCache) {
        PortfolioEntity portfolioEntity = portfolioCache.computeIfAbsent(
            portfolioName,
            name -> {
                Portfolio portfolio = new Portfolio(null, name, null);
                Portfolio savedPortfolio = portfolioPersistencePort.findByName(name)
                        .orElseGet(() -> portfolioPersistencePort.save(portfolio));
                return portfolioRepository.findByPrtName(savedPortfolio.getName())
                        .orElseThrow(() -> new RuntimeException("Portfolio no encontrado después de guardar"));
            }
        );
        
        Optional<Price> initialPrice = pricePersistencePort.findByAssetNameAndDate(
                asset.getAssetName(), INITIAL_DATE);
        
        if (initialPrice.isEmpty()) {
            log.warn("No se encontró precio inicial para el activo '{}' en la fecha {}. " +
                    "No se puede calcular la cantidad. Guardando weight como cantidad temporal.",
                    asset.getAssetName(), INITIAL_DATE);
            Holding holding = new Holding();
            holding.setAsset(asset);
            holding.setQuantity(weight);
            holdingPersistenceAdapter.saveWithPortfolio(holding, portfolioEntity);
            return;
        }
        
        BigDecimal assetPrice = initialPrice.get().getPrice();
        
        BigDecimal quantity = portfolioCalculator.calculateInitialQuantity(
                weight,
                initialPortfolioValue,
                assetPrice
        );
        
        log.debug("Cantidad calculada para activo '{}' en portafolio '{}': weight={}, price={}, quantity={}",
                asset.getAssetName(), portfolioName, weight, assetPrice, quantity);
        
        Holding holding = new Holding();
        holding.setAsset(asset);
        holding.setQuantity(quantity);
        holdingPersistenceAdapter.saveWithPortfolio(holding, portfolioEntity);
    }
    
    private void processPreciosSheet(Sheet sheet) {
        boolean filterByWeights = !validAssetsFromWeights.isEmpty();
        
        int headerRowIndex = findHeaderRow(sheet);
        if (headerRowIndex < 0) {
            log.warn("No se encontró fila de encabezados en la hoja Precios");
            return;
        }
        
        Row headerRow = sheet.getRow(headerRowIndex);
        Map<Integer, String> assetColumnMap = new HashMap<>();
        
        for (int colIndex = 1; colIndex <= headerRow.getLastCellNum(); colIndex++) {
            Cell cell = headerRow.getCell(colIndex);
            if (cell != null) {
                String headerName = getCellValueAsString(headerRow, colIndex);
                if (headerName != null && !headerName.trim().isEmpty()) {
                    headerName = headerName.trim();
                    
                    if (filterByWeights) {
                        String matchedAsset = findMatchingAsset(headerName, validAssetsFromWeights);
                        if (matchedAsset != null) {
                            assetColumnMap.put(colIndex, matchedAsset);
                            log.debug("Activo mapeado: '{}' (Precios) -> '{}' (Weights) en columna {}", 
                                    headerName, matchedAsset, colIndex);
                        } else {
                            log.debug("Activo '{}' de Precios no encontrado en Weights, ignorado", headerName);
                        }
                    } else {
                        assetColumnMap.put(colIndex, headerName);
                        log.debug("Activo encontrado en columna {}: {}", colIndex, headerName);
                    }
                }
            }
        }
        
        if (assetColumnMap.isEmpty()) {
            log.warn("No se encontraron activos en la hoja Precios");
            return;
        }
        
        log.info("Procesando {} activos en la hoja Precios", assetColumnMap.size());
        
        int pricesSaved = 0;
        int pricesSkipped = 0;
        final int FLUSH_INTERVAL = 50;
        
        for (int rowIndex = headerRowIndex + 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
            Row row = sheet.getRow(rowIndex);
            if (row == null || isEmptyRow(row)) {
                continue;
            }
            
            try {
                LocalDate date = getCellValueAsDate(row, 0);
                if (date == null) {
                    log.debug("No se pudo parsear la fecha en la fila {} (valor: {})", 
                            rowIndex + 1, getCellValueAsString(row, 0));
                    continue;
                }
                
                for (Map.Entry<Integer, String> entry : assetColumnMap.entrySet()) {
                    int colIndex = entry.getKey();
                    String assetName = entry.getValue();
                    
                    Optional<Price> existingPrice = pricePersistencePort.findByAssetNameAndDate(assetName, date);
                    if (existingPrice.isPresent()) {
                        pricesSkipped++;
                        log.debug("Precio duplicado omitido: activo={}, fecha={}", assetName, date);
                        continue;
                    }
                    
                    BigDecimal priceValue = getCellValueAsBigDecimalWithComma(row, colIndex);
                    if (priceValue != null && priceValue.compareTo(BigDecimal.ZERO) > 0) {
                        Asset asset = new Asset();
                        asset.setAssetName(assetName);
                        Asset savedAsset = assetPersistencePort.findByName(assetName)
                                .orElseGet(() -> assetPersistencePort.save(asset));
                        
                        Price price = new Price();
                        price.setAsset(savedAsset);
                        price.setPrice(priceValue);
                        price.setStartDate(date);
                        
                        try {
                            pricePersistencePort.save(price);
                            pricesSaved++;
                            
                            if (pricesSaved % FLUSH_INTERVAL == 0) {
                                entityManager.flush();
                                entityManager.clear();
                                log.info("Progreso: {} precios guardados (flush realizado)...", pricesSaved);
                            }
                        } catch (Exception e) {
                            log.error("Error al guardar precio para activo {} en fecha {}: {}", assetName, date, e.getMessage(), e);
                        }
                    }
                }
            } catch (Exception e) {
                log.error("Error procesando fila {} de Precios: {}", rowIndex + 1, e.getMessage(), e);
            }
        }
        
        entityManager.flush();
        
        log.info("Hoja Precios procesada: {} precios guardados, {} duplicados omitidos, {} activos válidos", 
                pricesSaved, pricesSkipped, assetColumnMap.size());
    }
    
    private String findMatchingAsset(String precioAssetName, Set<String> validAssets) {
        String normalizedPrecio = normalizeAssetName(precioAssetName);
        
        for (String validAsset : validAssets) {
            if (validAsset.equalsIgnoreCase(precioAssetName)) {
                return validAsset;
            }
        }
        
        for (String validAsset : validAssets) {
            String normalizedValid = normalizeAssetName(validAsset);
            if (normalizedValid.equals(normalizedPrecio)) {
                return validAsset;
            }
        }
        
        for (String validAsset : validAssets) {
            String normalizedValid = normalizeAssetName(validAsset);
            if (normalizedValid.contains(normalizedPrecio) || normalizedPrecio.contains(normalizedValid)) {
                return validAsset;
            }
        }
        
        return null;
    }
    
    private String normalizeAssetName(String name) {
        if (name == null) return "";
        return name.trim()
                .toLowerCase()
                .replaceAll("\\s+", "")
                .replace("+", "")
                .replace("/", "");
    }
    
    private BigDecimal getCellValueAsBigDecimalWithComma(Row row, Integer columnIndex) {
        if (columnIndex == null) {
            return null;
        }
        Cell cell = row.getCell(columnIndex);
        if (cell == null) {
            return null;
        }
        
        try {
            if (cell.getCellType() == CellType.NUMERIC) {
                return BigDecimal.valueOf(cell.getNumericCellValue());
            } else if (cell.getCellType() == CellType.STRING) {
                String valueStr = cell.getStringCellValue().trim();
                valueStr = valueStr.replace(",", ".");
                try {
                    return new BigDecimal(valueStr);
                } catch (NumberFormatException e) {
                    log.debug("No se pudo parsear número con coma: {}", valueStr);
                    return null;
                }
            } else if (cell.getCellType() == CellType.FORMULA) {
                try {
                    return BigDecimal.valueOf(cell.getNumericCellValue());
                } catch (Exception e) {
                    return null;
                }
            }
        } catch (Exception e) {
            log.debug("Error al obtener valor BigDecimal de celda: {}", e.getMessage());
        }
        
        return null;
    }
    
    private int findHeaderRow(Sheet sheet) {
        for (int i = 0; i <= Math.min(10, sheet.getLastRowNum()); i++) {
            Row row = sheet.getRow(i);
            if (row != null && !isEmptyRow(row)) {
                return i;
            }
        }
        return -1;
    }

    private boolean isExcelFile(MultipartFile file) {
        String filename = file.getOriginalFilename();
        if (filename == null) {
            return false;
        }
        String extension = filename.substring(filename.lastIndexOf(".") + 1).toLowerCase();
        return extension.equals("xlsx") || extension.equals("xls");
    }

    private Map<String, Integer> mapColumnHeaders(Row headerRow) {
        Map<String, Integer> columnMap = new HashMap<>();
        
        for (Cell cell : headerRow) {
            if (cell != null) {
                String headerName = "";
                if (cell.getCellType() == CellType.STRING) {
                    headerName = cell.getStringCellValue().trim().toLowerCase();
                } else if (cell.getCellType() == CellType.NUMERIC) {
                    headerName = String.valueOf(cell.getNumericCellValue()).toLowerCase();
                } else if (cell.getCellType() == CellType.FORMULA) {
                    try {
                        headerName = cell.getStringCellValue().trim().toLowerCase();
                    } catch (Exception e) {
                        log.warn("No se pudo leer el valor de la fórmula en columna {}", cell.getColumnIndex());
                    }
                }
                
                if (headerName.contains("portfolio") || headerName.contains("portafolio")) {
                    columnMap.put("portfolio", cell.getColumnIndex());
                    log.debug("Columna Portfolio encontrada en índice: {}", cell.getColumnIndex());
                } else if (headerName.contains("asset") || headerName.contains("activo") || headerName.contains("nombre")) {
                    columnMap.put("asset", cell.getColumnIndex());
                    log.debug("Columna Asset encontrada en índice: {}", cell.getColumnIndex());
                } else if (headerName.contains("quantity") || headerName.contains("cantidad") || headerName.contains("qty")) {
                    columnMap.put("quantity", cell.getColumnIndex());
                    log.debug("Columna Quantity encontrada en índice: {}", cell.getColumnIndex());
                } else if (headerName.contains("price") || headerName.contains("precio")) {
                    columnMap.put("price", cell.getColumnIndex());
                    log.debug("Columna Price encontrada en índice: {}", cell.getColumnIndex());
                } else if (headerName.contains("date") || headerName.contains("fecha")) {
                    columnMap.put("date", cell.getColumnIndex());
                    log.debug("Columna Date encontrada en índice: {}", cell.getColumnIndex());
                }
            }
        }
        
        if (!columnMap.containsKey("asset")) {
            throw new RuntimeException("No se encontró la columna de Asset/Activo en el Excel");
        }
        
        log.info("Columnas mapeadas: {}", columnMap);
        return columnMap;
    }

    private boolean isEmptyRow(Row row) {
        for (Cell cell : row) {
            if (cell != null && cell.getCellType() != CellType.BLANK) {
                return false;
            }
        }
        return true;
    }

    private void processRow(Row row, Map<String, Integer> columnMap, Map<String, PortfolioEntity> portfolioCache) {
        String assetName = getCellValueAsString(row, columnMap.get("asset"));
        if (assetName == null || assetName.trim().isEmpty()) {
            return;
        }
        
        Asset asset = new Asset();
        asset.setAssetName(assetName.trim());
        
        Asset savedAsset = assetPersistencePort.findByName(asset.getAssetName())
                .orElseGet(() -> assetPersistencePort.save(asset));
        
        if (columnMap.containsKey("portfolio")) {
            String portfolioName = getCellValueAsString(row, columnMap.get("portfolio"));
            if (portfolioName != null && !portfolioName.trim().isEmpty()) {
                PortfolioEntity portfolioEntity = portfolioCache.computeIfAbsent(
                    portfolioName.trim(),
                    name -> {
                        Portfolio portfolio = new Portfolio(null, name.trim(), null);
                        Portfolio savedPortfolio = portfolioPersistencePort.findByName(name.trim())
                                .orElseGet(() -> portfolioPersistencePort.save(portfolio));
                        return portfolioRepository.findByPrtName(savedPortfolio.getName())
                                .orElseThrow(() -> new RuntimeException("Portfolio no encontrado después de guardar"));
                    }
                );
                
                if (columnMap.containsKey("quantity")) {
                    Double quantity = getCellValueAsDouble(row, columnMap.get("quantity"));
                    if (quantity != null && quantity > 0) {
                        Holding holding = new Holding();
                        holding.setAsset(savedAsset);
                        holding.setQuantity(BigDecimal.valueOf(quantity));
                        holdingPersistenceAdapter.saveWithPortfolio(holding, portfolioEntity);
                    }
                }
            }
        }
        
        if (columnMap.containsKey("price") && columnMap.containsKey("date")) {
            BigDecimal priceValue = getCellValueAsBigDecimal(row, columnMap.get("price"));
            LocalDate date = getCellValueAsDate(row, columnMap.get("date"));
            
            log.debug("Procesando precio para asset {}: precio={}, fecha={}", assetName, priceValue, date);
            
            if (priceValue != null && date != null) {
                try {
                    Price price = new Price();
                    price.setAsset(savedAsset);
                    price.setPrice(priceValue);
                    price.setStartDate(date);
                    pricePersistencePort.save(price);
                    log.info("Precio guardado exitosamente para asset {}: precio={}, fecha={}", assetName, priceValue, date);
                } catch (Exception e) {
                    log.error("Error al guardar precio para asset {}: {}", assetName, e.getMessage(), e);
                }
            } else {
                log.warn("No se pudo procesar precio para asset {}: precio={}, fecha={}", assetName, priceValue, date);
            }
        } else {
            log.debug("Columnas de precio/fecha no encontradas. Columnas disponibles: {}", columnMap.keySet());
        }
    }

    private String getCellValueAsString(Row row, Integer columnIndex) {
        if (columnIndex == null) {
            return null;
        }
        Cell cell = row.getCell(columnIndex);
        if (cell == null) {
            return null;
        }
        
        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue().toString();
                } else {
                    return String.valueOf((long) cell.getNumericCellValue());
                }
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                return cell.getCellFormula();
            default:
                return null;
        }
    }

    private Double getCellValueAsDouble(Row row, Integer columnIndex) {
        if (columnIndex == null) {
            return null;
        }
        Cell cell = row.getCell(columnIndex);
        if (cell == null) {
            return null;
        }
        
        switch (cell.getCellType()) {
            case NUMERIC:
                return cell.getNumericCellValue();
            case STRING:
                try {
                    return Double.parseDouble(cell.getStringCellValue().trim());
                } catch (NumberFormatException e) {
                    return null;
                }
            case FORMULA:
                try {
                    return cell.getNumericCellValue();
                } catch (Exception e) {
                    return null;
                }
            default:
                return null;
        }
    }

    private BigDecimal getCellValueAsBigDecimal(Row row, Integer columnIndex) {
        Double value = getCellValueAsDouble(row, columnIndex);
        return value != null ? BigDecimal.valueOf(value) : null;
    }

    private LocalDate getCellValueAsDate(Row row, Integer columnIndex) {
        if (columnIndex == null) {
            log.debug("Índice de columna de fecha es null");
            return null;
        }
        Cell cell = row.getCell(columnIndex);
        if (cell == null) {
            log.debug("Celda de fecha en columna {} es null", columnIndex);
            return null;
        }
        
        try {
            CellType cellType = cell.getCellType();
            log.debug("Tipo de celda de fecha en columna {}: {}", columnIndex, cellType);
            
            // Si es numérico y está formateado como fecha
            if (cellType == CellType.NUMERIC) {
                if (DateUtil.isCellDateFormatted(cell)) {
                    Date date = cell.getDateCellValue();
                    LocalDate localDate = date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
                    log.debug("Fecha parseada desde formato Excel: {}", localDate);
                    return localDate;
                } else {
                    // Puede ser un número serial de Excel (días desde 1900-01-01)
                    double numericValue = cell.getNumericCellValue();
                    // Excel cuenta desde 1900-01-01, pero tiene un bug del año 1900
                    // Para fechas después de 1900, usamos el valor directamente
                    if (numericValue > 0 && numericValue < 100000) {
                        // Convertir número serial de Excel a LocalDate
                        // Excel: 1 = 1900-01-01, pero Excel tiene un bug: trata 1900 como año bisiesto
                        // La fecha real de inicio es 1899-12-30
                        LocalDate excelEpoch = LocalDate.of(1899, 12, 30);
                        LocalDate localDate = excelEpoch.plusDays((long) numericValue);
                        log.debug("Fecha parseada desde número serial Excel {}: {}", numericValue, localDate);
                        return localDate;
                    }
                }
            } 
            // Si es string, intentar parsear
            else if (cellType == CellType.STRING) {
                String dateStr = cell.getStringCellValue().trim();
                log.debug("Intentando parsear fecha desde string: {}", dateStr);
                
                // Intentar diferentes formatos de fecha comunes
                String[] dateFormats = {
                    "dd-MM-yy",      // 15-02-22
                    "dd/MM/yy",       // 15/02/22
                    "dd-MM-yyyy",     // 15-02-2022
                    "dd/MM/yyyy",     // 15/02/2022
                    "yyyy-MM-dd",     // 2022-02-15
                    "MM/dd/yyyy",     // 02/15/2022
                    "yyyy/MM/dd"      // 2022/02/15
                };
                
                for (String format : dateFormats) {
                    try {
                        java.time.format.DateTimeFormatter formatter = java.time.format.DateTimeFormatter.ofPattern(format);
                        LocalDate localDate = LocalDate.parse(dateStr, formatter);
                        log.debug("Fecha parseada desde string con formato {}: {}", format, localDate);
                        return localDate;
                    } catch (Exception ignored) {
                        // Continuar con el siguiente formato
                    }
                }
                
                // Intentar parseo ISO estándar
                try {
                    LocalDate localDate = LocalDate.parse(dateStr);
                    log.debug("Fecha parseada desde string ISO: {}", localDate);
                    return localDate;
                } catch (Exception ignored) {
                    log.warn("No se pudo parsear la fecha desde string: {}", dateStr);
                }
            }
            // Si es fórmula, evaluar
            else if (cellType == CellType.FORMULA) {
                try {
                    if (DateUtil.isCellDateFormatted(cell)) {
                        Date date = cell.getDateCellValue();
                        LocalDate localDate = date.toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
                        log.debug("Fecha parseada desde fórmula: {}", localDate);
                        return localDate;
                    }
                } catch (Exception e) {
                    log.warn("Error al evaluar fórmula de fecha: {}", e.getMessage());
                }
            }
        } catch (Exception e) {
            log.error("Error al parsear la fecha en la columna {}: {}", columnIndex, e.getMessage(), e);
        }
        
        log.warn("No se pudo convertir la celda en columna {} a fecha. Tipo: {}", columnIndex, cell.getCellType());
        return null;
    }
}
