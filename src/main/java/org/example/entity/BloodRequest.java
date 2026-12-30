package org.example.entity;

import jakarta.persistence.*;
import org.example.enums.*;

@Entity
@Table(name = "blood_requests")
public class BloodRequest {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long hospitalId;
    @Enumerated(EnumType.STRING)
    private BloodGroup bloodGroup;
    @Enumerated(EnumType.STRING)
    private BloodComponent component;
    private int units;
    @Enumerated(EnumType.STRING)
    private RequestStatus status;

    protected BloodRequest() {
    }

    public BloodRequest(Long hospitalId, BloodGroup bloodGroup,
                        BloodComponent component, int units) {
        this.hospitalId = hospitalId;
        this.bloodGroup = bloodGroup;
        this.component = component;
        this.units = units;
        this.status = RequestStatus.PENDING;
    }

    public void changeStatus(RequestStatus status) { this.status = status; }

    public Long getId() { return id; }
    public Long getHospitalId() { return hospitalId; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public BloodComponent getComponent() { return component; }
    public int getUnits() { return units; }
    public RequestStatus getStatus() { return status; }
}