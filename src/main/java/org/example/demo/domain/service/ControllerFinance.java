package org.example.demo.domain.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.demo.domain.port.inbound.ControllerFinanceUseCase;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
@RequiredArgsConstructor
@Slf4j
public class ControllerFinance implements ControllerFinanceUseCase {

    private final ExcelImportService excelImportService;

    @Override
    public void importExcel(MultipartFile file) {
        log.info("Iniciando importación de Excel desde el controlador. Archivo: {}", file.getOriginalFilename());
        excelImportService.loadDataFromExcel(file);
        log.info("Importación de Excel completada exitosamente");
    }

}
