package org.example.is_lab1.services;

import jakarta.persistence.EntityNotFoundException;
import org.example.is_lab1.models.dto.ImportOperationDto;
import org.example.is_lab1.models.entity.ImportOperation;
import org.example.is_lab1.models.entity.ImportStatus;
import org.example.is_lab1.models.entity.Role;
import org.example.is_lab1.models.entity.User;
import org.example.is_lab1.models.entity.XaStatus;
import org.springframework.security.access.AccessDeniedException;
import org.example.is_lab1.repository.ImportOperationRepository;
import org.example.is_lab1.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;


@Service
public class ImportOperationService {
    private static final int PAGE_SIZE = 10;
    private static final int MAX_ERROR_LENGTH = 2000;

    private final ImportOperationRepository repository;
    private final UserRepository userRepository;

    public ImportOperationService(ImportOperationRepository repository, UserRepository userRepository) {
        this.repository = repository;
        this.userRepository = userRepository;
    }


    public record Started(Long id, String fileKey) {}


    @Transactional
    public Started start(User user, String fileName) {
        User owner = userRepository.findById(user.getId())
                .orElseThrow(() -> new EntityNotFoundException("User not found with id " + user.getId()));

        ImportOperation operation = new ImportOperation();
        operation.setUser(owner);
        operation.setStatus(ImportStatus.IN_PROGRESS);
        operation.setFileName(fileName);
        operation.setStartTime(LocalDateTime.now());
        operation.setXaXid(UUID.randomUUID().toString());
        operation.setXaStatus(XaStatus.ACTIVE);
        repository.save(operation);
        // ключ детерминирован: по записи в журнале всегда можно найти (и удалить) файл в хранилище
        String key = "imports/" + operation.getId() + "/" + safeName(fileName);
        operation.setFileKey(key);
        return new Started(operation.getId(), key);
    }


    @Transactional
    public void markPrepared(Long operationId) {
        ImportOperation operation = repository.findById(operationId)
                .orElseThrow(() -> new EntityNotFoundException("Import operation not found with id " + operationId));
        if (operation.getStatus() == ImportStatus.IN_PROGRESS) {
            operation.setXaStatus(XaStatus.PREPARED);
        }
    }


    @Transactional
    public boolean markRolledBack(Long operationId, String message, boolean fileUploaded) {
        ImportOperation operation = repository.findById(operationId).orElse(null);
        if (operation == null || operation.getStatus() != ImportStatus.IN_PROGRESS) {
            return false;
        }
        operation.setStatus(ImportStatus.FAILED);
        operation.setXaStatus(XaStatus.ROLLED_BACK);
        operation.setEndTime(LocalDateTime.now());
        operation.setAddedCount(null);
        operation.setErrorMessage(truncate(message));
        operation.setFileOrphaned(fileUploaded);
        if (!fileUploaded) {
            operation.setFileKey(null);
        }
        return true;
    }

    @Transactional
    public void markFileRemoved(Long operationId) {
        repository.findById(operationId).ifPresent(operation -> {
            operation.setFileOrphaned(false);
            operation.setFileKey(null);
        });
    }

    @Transactional(readOnly = true)
    public List<ImportOperation> findStale(LocalDateTime startedBefore) {
        return repository.findStale(startedBefore);
    }

    @Transactional(readOnly = true)
    public List<ImportOperation> findOrphaned() {
        return repository.findByFileOrphanedTrue();
    }


    @Transactional
    public void markFailed(Long operationId, String message) {
        markRolledBack(operationId, message, false);
    }

    public record FileRef(String fileName, String fileKey) {}


    @Transactional(readOnly = true)
    public FileRef getFileForDownload(Long id, User user) {
        ImportOperation operation = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Import operation not found with id " + id));
        boolean owner = operation.getUser().getId().equals(user.getId());
        if (user.getRole() != Role.ADMIN && !owner) {
            throw new AccessDeniedException("Нет доступа к файлу чужой операции импорта");
        }
        if (operation.getStatus() != ImportStatus.SUCCESS || operation.getFileKey() == null) {
            throw new EntityNotFoundException("Файл для операции " + id + " недоступен");
        }
        return new FileRef(operation.getFileName(), operation.getFileKey());
    }

    private static String safeName(String name) {
        if (name == null || name.isBlank()) {
            return "import.yaml";
        }
        return name.replaceAll("[^\\p{L}\\p{N}._-]", "_");
    }

    @Transactional(readOnly = true)
    public Page<ImportOperationDto> getHistory(User user, int page) {
        Pageable pageable = PageRequest.of(page, PAGE_SIZE, Sort.by(Sort.Direction.DESC, "id"));
        Page<ImportOperation> operations;
        if (user.getRole() == Role.ADMIN) {
            operations = repository.findAll(pageable);
        } else {
            operations = repository.findByUserId(user.getId(), pageable);
        }
        return operations.map(ImportOperationService::toDto);
    }

    @Transactional(readOnly = true)
    public ImportOperationDto getOperation(Long id) {
        ImportOperation operation = repository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Import operation not found with id " + id));
        return toDto(operation);
    }

    public static String truncate(String message) {
        if (message == null) {
            return null;
        }
        if (message.length() > MAX_ERROR_LENGTH) {
            return message.substring(0, MAX_ERROR_LENGTH) + "...";
        }
        return message;
    }

    private static ImportOperationDto toDto(ImportOperation operation) {
        Integer added = null;
        if (operation.getStatus() == ImportStatus.SUCCESS) {
            added = operation.getAddedCount();
        }
        return new ImportOperationDto(
                operation.getId(),
                operation.getUser().getUsername(),
                operation.getStatus(),
                operation.getStartTime(),
                operation.getEndTime(),
                operation.getFileName(),
                added,
                operation.getErrorMessage(),
                operation.getXaStatus(),
                operation.getStatus() == ImportStatus.SUCCESS && operation.getFileKey() != null
        );
    }
}
