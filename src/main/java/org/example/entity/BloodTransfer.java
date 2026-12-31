package org.example.entity;

import jakarta.persistence.*;
import org.example.enums.*;

@Entity
@Table(name = "blood_transfers")
public class BloodTransfer {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long fromHospitalId;
    private Long toHospitalId;
    @Enumerated(EnumType.STRING)
    private BloodGroup bloodGroup;
    @Enumerated(EnumType.STRING)
    private BloodComponent component;
    private int units;
    @Enumerated(EnumType.STRING)
    private TransferStatus status;

    protected BloodTransfer() {
    }

    public BloodTransfer(Long from, Long to, BloodGroup group,
                         BloodComponent component, int units) {
        this.fromHospitalId = from;
        this.toHospitalId = to;
        this.bloodGroup = group;
        this.component = component;
        this.units = units;
        this.status = TransferStatus.PENDING;
    }

    public void changeStatus(TransferStatus status) { this.status = status; }

    public Long getId() { return id; }
    public Long getFromHospitalId() { return fromHospitalId; }
    public Long getToHospitalId() { return toHospitalId; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public BloodComponent getComponent() { return component; }
    public int getUnits() { return units; }
    public TransferStatus getStatus() { return status; }
}