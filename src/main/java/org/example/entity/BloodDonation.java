package org.example.entity;

import jakarta.persistence.*;
import org.example.enums.BloodComponent;
import org.example.enums.DonationStatus;
import java.time.LocalDateTime;

@Entity
@Table(name = "blood_donations")
public class BloodDonation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long donorId;
    private Long hospitalId;
    @Enumerated(EnumType.STRING)
    private BloodComponent component;
    private LocalDateTime appointmentAt;
    @Enumerated(EnumType.STRING)
    private DonationStatus status;
    private String rejectReason;

    protected BloodDonation() {
    }

    public BloodDonation(Long donorId, Long hospitalId,
                         BloodComponent component, LocalDateTime appointmentAt) {
        this.donorId = donorId;
        this.hospitalId = hospitalId;
        this.component = component;
        this.appointmentAt = appointmentAt;
        this.status = DonationStatus.PENDING;
    }

    public void cancel() { status = DonationStatus.CANCELLED; }

    public void approve() { status = DonationStatus.APPROVED; }

    public void reject(String reason) {
        status = DonationStatus.REJECTED;
        rejectReason = reason;
    }

    public Long getId() { return id; }
    public Long getDonorId() { return donorId; }
    public Long getHospitalId() { return hospitalId; }
    public BloodComponent getComponent() { return component; }
    public LocalDateTime getAppointmentAt() { return appointmentAt; }
    public DonationStatus getStatus() { return status; }
    public String getRejectReason() { return rejectReason; }
}