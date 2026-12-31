package org.example.service;

import org.example.dto.StaffRequest;
import org.example.entity.*;
import org.example.enums.Role;
import org.example.repository.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class StaffService {
    private final HospitalStaffRepository staff;
    private final UserRepository users;
    private final HospitalRepository hospitals;
    private final PasswordEncoder encoder;

    public StaffService(HospitalStaffRepository staff, UserRepository users,
                        HospitalRepository hospitals, PasswordEncoder encoder) {
        this.staff = staff;
        this.users = users;
        this.hospitals = hospitals;
        this.encoder = encoder;
    }

    @Transactional
    public HospitalStaff create(String ownerEmail, StaffRequest r) {
        if (users.existsByEmail(r.email())) {
            throw new IllegalArgumentException("Bu e-posta zaten kayıtlı");
        }
        User user = users.save(new User(r.email(), encoder.encode(r.password()), Role.STAFF));
        HospitalStaff member = new HospitalStaff(user.getId(), hospitalId(ownerEmail));
        member.setPermissions(r.canVerify(), r.canManageStock(), r.canTransfer());
        return staff.save(member);
    }

    public List<HospitalStaff> list(String ownerEmail) {
        return staff.findByHospitalId(hospitalId(ownerEmail));
    }

    @Transactional
    public HospitalStaff update(String ownerEmail, Long id,
                                boolean verify, boolean stock, boolean transfer) {
        Long hospitalId = hospitalId(ownerEmail);
        HospitalStaff member = staff.findById(id)
                .filter(s -> s.getHospitalId().equals(hospitalId))
                .orElseThrow(() -> new IllegalArgumentException("Personel bulunamadı"));
        member.setPermissions(verify, stock, transfer);
        return member;
    }

    private Long hospitalId(String email) {
        Long userId = users.findByEmail(email).orElseThrow().getId();
        return hospitals.findByUserId(userId).orElseThrow().getId();
    }
}