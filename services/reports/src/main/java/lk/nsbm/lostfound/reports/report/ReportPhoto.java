package lk.nsbm.lostfound.reports.report;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "report_photos")
public class ReportPhoto {

    @Id
    @Column(name = "id", columnDefinition = "CHAR(36)", nullable = false, updatable = false)
    private String id;

    @Column(name = "uploader_id", columnDefinition = "CHAR(36)", nullable = false)
    private String uploaderId;

    @Column(name = "storage_reference", length = 1000, nullable = false)
    private String storageReference;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "report_id", columnDefinition = "CHAR(36)")
    private Report report;

    protected ReportPhoto() {
    }

    public ReportPhoto(String uploaderId, String storageReference) {
        this(UUID.randomUUID().toString(), uploaderId, storageReference);
    }

    public ReportPhoto(String id, String uploaderId, String storageReference) {
        this.id = id;
        this.uploaderId = uploaderId;
        this.storageReference = storageReference;
        this.createdAt = Instant.now();
    }

    void setReport(Report report) { this.report = report; }

    public String getId() { return id; }
    public String getUploaderId() { return uploaderId; }
    public String getStorageReference() { return storageReference; }
    public Instant getCreatedAt() { return createdAt; }
    public Report getReport() { return report; }
}
