package org.example.is_lab1.models.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "import_operation")
public class ImportOperation {
    @Id
    @SequenceGenerator(name = "import_operation_gen", sequenceName = "import_operation_seq", allocationSize = 1)
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "import_operation_gen")
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false)
    private ImportStatus status;

    @Column(name = "file_name")
    private String fileName;

    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @Column(name = "end_time")
    private LocalDateTime endTime;

    @Column(name = "added_count")
    private Integer addedCount;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    /** Ключ загруженного файла в S3-хранилище (null, пока файл не загружен или после отката). */
    @Column(name = "file_key", length = 512)
    private String fileKey;

    /** Идентификатор глобальной (БД + S3) транзакции. */
    @Column(name = "xa_xid", length = 64)
    private String xaXid;

    /** Фаза двухфазного коммита. */
    @Enumerated(EnumType.STRING)
    @Column(name = "xa_status", length = 16)
    private XaStatus xaStatus;

    /** Откат выполнен, но файл из S3 удалить не удалось - его удалит задача восстановления. */
    @Column(name = "file_orphaned", nullable = false)
    private boolean fileOrphaned;

    public ImportOperation() {}

    public Long getId() {
        return id;
    }

    public User getUser() {
        return user;
    }

    public ImportStatus getStatus() {
        return status;
    }

    public String getFileName() {
        return fileName;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public Integer getAddedCount() {
        return addedCount;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public void setStatus(ImportStatus status) {
        this.status = status;
    }

    public void setFileName(String fileName) {
        this.fileName = fileName;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public void setAddedCount(Integer addedCount) {
        this.addedCount = addedCount;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getFileKey() { return fileKey; }
    public void setFileKey(String fileKey) { this.fileKey = fileKey; }
    public String getXaXid() { return xaXid; }
    public void setXaXid(String xaXid) { this.xaXid = xaXid; }
    public XaStatus getXaStatus() { return xaStatus; }
    public void setXaStatus(XaStatus xaStatus) { this.xaStatus = xaStatus; }
    public boolean isFileOrphaned() { return fileOrphaned; }
    public void setFileOrphaned(boolean fileOrphaned) { this.fileOrphaned = fileOrphaned; }
}
