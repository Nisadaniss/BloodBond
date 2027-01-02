package org.example.entity;

import jakarta.persistence.*;
import org.example.enums.BloodComponent;
import org.example.enums.BloodGroup;
import java.time.LocalDate;

@Entity
@Table(name = "blood_stocks")
public class BloodStock {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long hospitalId;
    @Enumerated(EnumType.STRING)
    private BloodGroup bloodGroup;
    @Enumerated(EnumType.STRING)
    private BloodComponent component;
    private int units;
    private LocalDate expiresOn;

    protected BloodStock() {
    }

    public BloodStock(Long hospitalId, BloodGroup bloodGroup,
                      BloodComponent component, LocalDate expiresOn) {
        this.hospitalId = hospitalId;
        this.bloodGroup = bloodGroup;
        this.component = component;
        this.expiresOn = expiresOn;
    }

    public void addOne() { units++; }

    public Long getId() { return id; }
    public Long getHospitalId() { return hospitalId; }
    public BloodGroup getBloodGroup() { return bloodGroup; }
    public BloodComponent getComponent() { return component; }
    public int getUnits() { return units; }
    public LocalDate getExpiresOn() { return expiresOn; }

    public void remove(int amount) { units -= amount; }

    public void add(int amount) { units += amount; }
}