package org.example.is_lab1.services;

import org.example.is_lab1.models.entity.ImportOperation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;


@Service
public class ImportRecoveryService {
    private static final Logger log = LoggerFactory.getLogger(ImportRecoveryService.class);

    private final ImportOperationService operations;
    private final S3StorageService storage;
    private final long staleAfterSeconds;

    public ImportRecoveryService(ImportOperationService operations,
                                 S3StorageService storage,
                                 @Value("${import.recovery.stale-after-seconds:120}") long staleAfterSeconds) {
        this.operations = operations;
        this.storage = storage;
        this.staleAfterSeconds = staleAfterSeconds;
    }

    @Scheduled(fixedDelayString = "${import.recovery.interval-ms:30000}", initialDelayString = "${import.recovery.interval-ms:30000}")
    public void recover() {
        try {
            rollbackStale();
            cleanOrphans();
        } catch (RuntimeException e) {
            // БД или хранилище ещё недоступны - попробуем на следующем запуске
            log.warn("Задача восстановления импорта: {}", e.getMessage());
        }
    }

    private void rollbackStale() {
        LocalDateTime before = LocalDateTime.now().minusSeconds(staleAfterSeconds);
        for (ImportOperation op : operations.findStale(before)) {
            log.warn("Восстановление: операция {} зависла в фазе {}, откатываю", op.getId(), op.getXaStatus());
            boolean hasFile = op.getFileKey() != null;
            if (operations.markRolledBack(op.getId(),
                    "Операция прервана до завершения (сбой сервера или связи с БД), выполнен откат", hasFile)) {
                removeFile(op);
            }
        }
    }

    private void cleanOrphans() {
        for (ImportOperation op : operations.findOrphaned()) {
            removeFile(op);
        }
    }

    private void removeFile(ImportOperation op) {
        if (op.getFileKey() == null) {
            operations.markFileRemoved(op.getId());
            return;
        }
        try {
            storage.delete(op.getFileKey());
            operations.markFileRemoved(op.getId());
            log.info("Восстановление: файл {} удалён из хранилища (операция {})", op.getFileKey(), op.getId());
        } catch (RuntimeException e) {
            log.warn("Восстановление: файл {} пока удалить не удалось: {}", op.getFileKey(), e.getMessage());
        }
    }
}
