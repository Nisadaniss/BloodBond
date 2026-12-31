package org.example.service;

import org.example.dto.ReportRow;
import org.example.repository.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.util.*;

@Service
public class ReportService {
    private final JdbcTemplate jdbc;
    private final UserRepository users;
    private final HospitalRepository hospitals;

    public ReportService(JdbcTemplate jdbc, UserRepository users,
                         HospitalRepository hospitals) {
        this.jdbc = jdbc;
        this.users = users;
        this.hospitals = hospitals;
    }

    public List<ReportRow> report(String email, LocalDate from, LocalDate to) {
        if (from.isAfter(to)) {
            throw new IllegalArgumentException("Başlangıç tarihi bitişten sonra olamaz");
        }
        Long userId = users.findByEmail(email).orElseThrow().getId();
        Long h = hospitals.findByUserId(userId).orElseThrow().getId();
        LocalDate end = to.plusDays(1);
        List<ReportRow> rows = new ArrayList<>();

        add(rows, "Bağış", """
                SELECT status, COUNT(*) FROM blood_donations
                WHERE hospital_id = ? AND appointment_at >= ? AND appointment_at < ?
                GROUP BY status ORDER BY status""", h, from, end);

        add(rows, "Talep", """
                SELECT status, COUNT(*) FROM blood_requests
                WHERE hospital_id = ? AND created_at >= ? AND created_at < ?
                GROUP BY status ORDER BY status""", h, from, end);

        add(rows, "Stok hareketi", """
                SELECT CASE WHEN m.quantity > 0 THEN 'Giriş' ELSE 'Çıkış' END,
                       SUM(ABS(m.quantity))
                FROM stock_movements m JOIN blood_stocks s ON s.id = m.stock_id
                WHERE s.hospital_id = ? AND m.created_at >= ? AND m.created_at < ?
                GROUP BY 1 ORDER BY 1""", h, from, end);

        add(rows, "Güncel stok", """
                SELECT blood_group || ' ' || component, SUM(units) FROM blood_stocks
                WHERE hospital_id = ? AND expires_on > CURRENT_DATE
                GROUP BY 1 ORDER BY 1""", h);

        return rows;
    }

    public String csv(String email, LocalDate from, LocalDate to) {
        StringBuilder csv = new StringBuilder("\uFEFFKategori;Ayrıntı;Değer\n");
        for (ReportRow r : report(email, from, to)) {
            csv.append(r.category()).append(';')
                    .append(r.detail()).append(';')
                    .append(r.value()).append('\n');
        }
        return csv.toString();
    }

    private void add(List<ReportRow> rows, String category, String sql, Object... args) {
        rows.addAll(jdbc.query(sql,
                (rs, i) -> new ReportRow(category, rs.getString(1), rs.getLong(2)), args));
    }
}