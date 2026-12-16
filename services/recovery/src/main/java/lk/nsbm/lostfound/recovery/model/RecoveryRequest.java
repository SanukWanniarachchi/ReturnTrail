package lk.nsbm.lostfound.recovery.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "recovery_requests")
public class RecoveryRequest {

    @Id
    @Column(name = "recovery_id", nullable = false, updatable = false, length = 36)
    private String recoveryId;

    @Column(name = "match_id", nullable = false, length = 36)
    private String matchId;

    @Column(name = "lost_report_id", nullable = false, length = 36)
    private String lostReportId;

    @Column(name = "found_report_id", nullable = false, length = 36)
    private String foundReportId;

    @Column(name = "lost_owner_id", nullable = false, length = 36)
    private String lostOwnerId;

    @Column(name = "found_owner_id", nullable = false, length = 36)
    private String foundOwnerId;

    @Column(name = "ownership_detail", nullable = false, columnDefinition = "TEXT")
    private String ownershipDetail;

    @Column(name = "ownership_verified", nullable = false)
    private Boolean ownershipVerified = false;

    @Column(name = "share_contact", nullable = false)
    private Boolean shareContact = false;

    @Column(name = "contact_number", length = 20)
    private String contactNumber;

    @Column(name = "contact_shared", nullable = false)
    private Boolean contactShared = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private RecoveryStatus status;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    protected void onCreate() {
        if (this.recoveryId == null || this.recoveryId.isBlank()) {
            this.recoveryId = UUID.randomUUID().toString();
        }
        Instant now = Instant.now();
        if (this.createdAt == null) {
            this.createdAt = now;
        }
        if (this.updatedAt == null) {
            this.updatedAt = now;
        }
        if (this.ownershipVerified == null) {
            this.ownershipVerified = false;
        }
        if (this.shareContact == null) {
            this.shareContact = false;
        }
        if (this.contactShared == null) {
            this.contactShared = false;
        }
        if (this.status == null) {
            this.status = RecoveryStatus.REQUESTED;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public String getRecoveryId() {
        return recoveryId;
    }

    public void setRecoveryId(String recoveryId) {
        this.recoveryId = recoveryId;
    }

    public String getMatchId() {
        return matchId;
    }

    public void setMatchId(String matchId) {
        this.matchId = matchId;
    }

    public String getLostReportId() {
        return lostReportId;
    }

    public void setLostReportId(String lostReportId) {
        this.lostReportId = lostReportId;
    }

    public String getFoundReportId() {
        return foundReportId;
    }

    public void setFoundReportId(String foundReportId) {
        this.foundReportId = foundReportId;
    }

    public String getLostOwnerId() {
        return lostOwnerId;
    }

    public void setLostOwnerId(String lostOwnerId) {
        this.lostOwnerId = lostOwnerId;
    }

    public String getFoundOwnerId() {
        return foundOwnerId;
    }

    public void setFoundOwnerId(String foundOwnerId) {
        this.foundOwnerId = foundOwnerId;
    }

    public String getOwnershipDetail() {
        return ownershipDetail;
    }

    public void setOwnershipDetail(String ownershipDetail) {
        this.ownershipDetail = ownershipDetail;
    }

    public Boolean getOwnershipVerified() {
        return ownershipVerified;
    }

    public void setOwnershipVerified(Boolean ownershipVerified) {
        this.ownershipVerified = ownershipVerified;
    }

    public Boolean getShareContact() {
        return shareContact;
    }

    public void setShareContact(Boolean shareContact) {
        this.shareContact = shareContact;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber;
    }

    public Boolean getContactShared() {
        return contactShared;
    }

    public void setContactShared(Boolean contactShared) {
        this.contactShared = contactShared;
    }

    public RecoveryStatus getStatus() {
        return status;
    }

    public void setStatus(RecoveryStatus status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
