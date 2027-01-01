package org.example.controller;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.util.*;

@RestController
public class UiController {
    private final JdbcTemplate db;

    public UiController(JdbcTemplate db) { this.db = db; }

    @GetMapping("/api/me")
    public Map<String, Object> me(Authentication a) {
        return db.queryForMap("""
            SELECT u.role, COALESCE(p.full_name, h.name, sh.name, u.email) AS name
            FROM users u
            LEFT JOIN donor_profiles p ON p.user_id = u.id
            LEFT JOIN hospitals h ON h.user_id = u.id
            LEFT JOIN hospital_staff s ON s.user_id = u.id
            LEFT JOIN hospitals sh ON sh.id = s.hospital_id
            WHERE u.email = ?""", a.getName());
    }

    @GetMapping("/api/hospitals")
    public List<Map<String, Object>> hospitals() {
        return db.queryForList("SELECT id, name, city FROM hospitals ORDER BY name");
    }

    @GetMapping("/api/hospital/donations")
    public List<Map<String, Object>> donations(Authentication a) {
        return db.queryForList("""
            SELECT d.id, p.full_name AS name, p.blood_group AS bg, d.component,
                   d.appointment_at::text AS at, d.status
            FROM blood_donations d
            JOIN donor_profiles p ON p.id = d.donor_id
            JOIN users u ON u.email = ?
            WHERE d.hospital_id IN (SELECT id FROM hospitals WHERE user_id = u.id
                UNION SELECT hospital_id FROM hospital_staff WHERE user_id = u.id)
            ORDER BY d.id DESC""", a.getName());
    }

    @GetMapping("/api/emergencies")
    public List<Map<String, Object>> emergencies(Authentication a) {
        return db.queryForList("""
            SELECT r.id, h.name, r.blood_group AS bg, r.component, r.units
            FROM blood_requests r
            JOIN emergency_requests e ON e.request_id = r.id
            JOIN hospitals h ON h.id = r.hospital_id
            JOIN donor_profiles p ON p.blood_group = r.blood_group
                 AND lower(p.city) = lower(h.city)
            JOIN users u ON u.id = p.user_id
            WHERE u.email = ? AND r.status = 'PENDING'""", a.getName());
    }
}