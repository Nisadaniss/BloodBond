package org.example.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "hospital_staff")
public class HospitalStaff {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long userId;
    private Long hospitalId;
    private boolean canVerify;
    private boolean canManageStock;
    private boolean canTransfer;

    protected HospitalStaff() {
    }

    public HospitalStaff(Long userId, Long hospitalId) {
        this.userId = userId;
        this.hospitalId = hospitalId;
    }

    public void setPermissions(boolean verify, boolean stock, boolean transfer) {
        canVerify = verify;
        canManageStock = stock;
        canTransfer = transfer;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public Long getHospitalId() { return hospitalId; }
    public boolean isCanVerify() { return canVerify; }
    public boolean isCanManageStock() { return canManageStock; }
    public boolean isCanTransfer() { return canTransfer; }
}