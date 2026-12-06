package lk.nsbm.lostfound.reports.report;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "reports")
public class Report {

    @Id
    @Column(name = "id", columnDefinition = "CHAR(36)", nullable = false, updatable = false)
    private String id;

    @Column(name = "owner_id", columnDefinition = "CHAR(36)", nullable = false)
    private String ownerId;

    @Column(name = "item_name", length = 150, nullable = false)
    private String itemName;

    @Column(name = "report_type", length = 10, nullable = false)
    private String reportType;

    @Column(name = "category", length = 30, nullable = false)
    private String category;

    @Column(name = "campus_location", length = 200, nullable = false)
    private String campusLocation;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @Column(name = "description", length = 2000, nullable = false)
    private String description;

    @Column(name = "status", length = 10, nullable = false)
    private String status = "OPEN";

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "return_recovery_id", columnDefinition = "CHAR(36)")
    private String returnRecoveryId;

    @OneToMany(mappedBy = "report", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ReportPhoto> photos = new ArrayList<>();

    protected Report() {
    }

    public Report(String ownerId, String itemName, String reportType, String category,
                  String campusLocation, OffsetDateTime occurredAt, String description) {
        this.id = UUID.randomUUID().toString();
        this.ownerId = ownerId;
        this.itemName = itemName;
        this.reportType = reportType;
        this.category = category;
        this.campusLocation = campusLocation;
        this.occurredAt = occurredAt.toInstant();
        this.description = description;
        this.status = "OPEN";
        this.createdAt = Instant.now();
    }

    public void addPhoto(ReportPhoto photo) {
        photos.add(photo);
        photo.setReport(this);
    }

    public void markReturnedForRecovery(String recoveryId) {
        this.status = "RETURNED";
        this.returnRecoveryId = recoveryId;
    }

    public String getId() { return id; }
    public String getOwnerId() { return ownerId; }
    public String getItemName() { return itemName; }
    public String getReportType() { return reportType; }
    public String getCategory() { return category; }
    public String getCampusLocation() { return campusLocation; }
    public Instant getOccurredAt() { return occurredAt; }
    public String getDescription() { return description; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
    public String getReturnRecoveryId() { return returnRecoveryId; }
    public List<ReportPhoto> getPhotos() { return photos; }
}
