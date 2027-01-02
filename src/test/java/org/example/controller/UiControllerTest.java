package org.example.controller;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.Authentication;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;

@Tag("mockito")
@ExtendWith(MockitoExtension.class)
class UiControllerTest {
    @Mock JdbcTemplate db;
    @Mock Authentication auth;
    @InjectMocks UiController controller;

    @Test
    @DisplayName("Oturum bilgisi e-postaya göre sorgulanır")
    void me_whenGirisli_sorguSonucuDoner() {
        Map<String, Object> row = Map.of("role", "DONOR");
        when(auth.getName()).thenReturn("a@test.com");
        when(db.queryForMap(anyString(), eq("a@test.com"))).thenReturn(row);

        assertSame(row, controller.me(auth));
    }

    @Test
    @DisplayName("Hastaneler listelenir")
    void hospitals_whenCagrilir_listeDoner() {
        List<Map<String, Object>> rows = List.of();
        when(db.queryForList(anyString())).thenReturn(rows);

        assertSame(rows, controller.hospitals());
    }

    @Test
    @DisplayName("Bağış kayıtları kullanıcıya göre sorgulanır")
    void donations_whenCagrilir_listeDoner() {
        List<Map<String, Object>> rows = List.of();
        when(auth.getName()).thenReturn("h@test.com");
        when(db.queryForList(anyString(), eq("h@test.com"))).thenReturn(rows);

        assertSame(rows, controller.donations(auth));
    }

    @Test
    @DisplayName("Acil ihtiyaçlar kullanıcıya göre sorgulanır")
    void emergencies_whenCagrilir_listeDoner() {
        List<Map<String, Object>> rows = List.of();
        when(auth.getName()).thenReturn("d@test.com");
        when(db.queryForList(anyString(), eq("d@test.com"))).thenReturn(rows);

        assertSame(rows, controller.emergencies(auth));
    }
}
