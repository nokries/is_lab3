package org.example.is_lab1.controllers;

import org.example.is_lab1.models.dto.ImportOperationDto;
import org.example.is_lab1.models.entity.User;
import org.example.is_lab1.services.ImportOperationService;
import org.example.is_lab1.services.ImportService;
import org.example.is_lab1.services.S3StorageService;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.nio.charset.StandardCharsets;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/import")
public class ImportController {
    private final ImportService importService;
    private final ImportOperationService operationService;

    private final S3StorageService storage;

    public ImportController(ImportService importService, ImportOperationService operationService,
                            S3StorageService storage) {
        this.importService = importService;
        this.operationService = operationService;
        this.storage = storage;
    }

    @PostMapping("/upload")
    public ResponseEntity<ImportOperationDto> upload(@RequestParam("file") MultipartFile file,
                                                     @AuthenticationPrincipal User user) {
        if (file.isEmpty()) {
            throw new IllegalArgumentException("Файл пуст");
        }
        String name = file.getOriginalFilename();
        if (name == null || !(name.endsWith(".yaml") || name.endsWith(".yml"))) {
            throw new IllegalArgumentException("Допускаются только файлы формата .yaml или .yml");
        }
        return ResponseEntity.ok(importService.importFromYaml(file, user));
    }

    @GetMapping("/history")
    public ResponseEntity<Page<ImportOperationDto>> history(@RequestParam(defaultValue = "0") int page,
                                                            @AuthenticationPrincipal User user) {
        return ResponseEntity.ok(operationService.getHistory(user, page));
    }


    @GetMapping("/{id}/file")
    public ResponseEntity<InputStreamResource> download(@PathVariable Long id,
                                                        @AuthenticationPrincipal User user) {
        ImportOperationService.FileRef ref = operationService.getFileForDownload(id, user);
        ResponseInputStream<GetObjectResponse> stream = storage.download(ref.fileKey());
        String name = ref.fileName() != null ? ref.fileName() : "import.yaml";
        ResponseEntity.BodyBuilder response = ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(name, StandardCharsets.UTF_8).build().toString())
                .contentType(MediaType.parseMediaType("application/x-yaml"));
        Long length = stream.response().contentLength();
        if (length != null) {
            response.contentLength(length);
        }
        return response.body(new InputStreamResource(stream));
    }
}
