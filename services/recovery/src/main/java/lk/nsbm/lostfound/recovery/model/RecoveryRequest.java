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

    @Column(name = "match_id", nullable = false)
    private String matchId;

    @Column(name = "lost_report_id")
    private String lostReportId;

    @Column(name = "found_report_id")
    private String foundReportId;

    @Column(name = "lost_owner_id")
    private String lostOwnerId;

    @Column(name = "found_owner_id")
    private String foundOwnerId;

    @Column(name = "ownership_detail", length = 1000)
    private String ownershipDetail;

    @Column(name = "ownership_verified")
    private Boolean ownershipVerified;

    @Column(name = "share_contact")
    private Boolean shareContact;

    @Column(name = "contact_number", length = 50)
    private String contactNumber;

    @Column(name = "contact_shared", nullable = false)
    private Boolean contactShared = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 40)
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
        this.createdAt = now;
        this.updatedAt = now;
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
