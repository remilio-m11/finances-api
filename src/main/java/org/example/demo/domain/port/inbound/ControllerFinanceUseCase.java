package org.example.demo.domain.port.inbound;

import org.springframework.web.multipart.MultipartFile;

public interface ControllerFinanceUseCase {

    void importExcel(MultipartFile file);
}
