package org.example.service;

import org.example.dto.*;
import org.example.entity.*;
import org.example.enums.*;
import org.example.repository.*;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.*;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@Tag("mockito")
@ExtendWith(MockitoExtension.class)
class BrotherhoodServiceTest {

    @Mock BrotherhoodRepository matches;
    @Mock DonorProfileRepository donors;
    @Mock BloodDonationRepository donations;
    @Mock NotificationRepository notifications;
    @Mock DonorProfileService profiles;
    @InjectMocks BrotherhoodService service;

    private void assertError(String message, org.junit.jupiter.api.function.Executable action) {
        assertEquals(message, assertThrows(IllegalArgumentException.class, action).getMessage());
    }

    private DonorProfile donor(long id, String city, boolean consent) {
        DonorProfile d = mock(DonorProfile.class);
        lenient().when(d.getId()).thenReturn(id);
        lenient().when(d.getUserId()).thenReturn(id + 100);
        lenient().when(d.getCity()).thenReturn(city);
        lenient().when(d.getFullName()).thenReturn("Bağışçı " + id);
        lenient().when(d.getBloodGroup()).thenReturn(BloodGroup.A_POS);
        lenient().when(d.isBrotherhoodConsent()).thenReturn(consent);
        return d;
    }

    private void approvedDonations(long donorId, long count) {
        lenient().when(donations.countByDonorIdAndStatus(donorId, DonationStatus.APPROVED))
                .thenReturn(count);
    }

    private DonorProfile me(DonorProfile d) {
        when(profiles.get("a@test.com")).thenReturn(d);
        return d;
    }

    private BrotherhoodMatch stored(MatchStatus status) {
        BrotherhoodMatch m = new BrotherhoodMatch(1L, 2L);
        m.changeStatus(status);
        when(matches.findById(9L)).thenReturn(Optional.of(m));
        return m;
    }

    @Test
    @DisplayName("Uygun iki bağışçı eşleşir ve ikisine bildirim gider")
    void matchFor_whenIkisiUygun_eslesirVeBildirir() {
        DonorProfile a = donor(1, "Elazığ", true);
        DonorProfile b = donor(2, "ELAZIĞ", true);
        approvedDonations(1, 2);
        approvedDonations(2, 2);
        when(donors.findAll()).thenReturn(List.of(a, b));

        assertEquals(1, service.matchFor(a));

        verify(matches).save(any());
        verify(notifications, times(2)).save(any());
    }

    @ParameterizedTest
    @CsvSource({"false, 2, 0", "true, 1, 0", "true, 2, 5"})
    @DisplayName("İzin, bağış sayısı veya kapasite uymazsa eşleşme aranmaz")
    void matchFor_whenBenUygunDegil_eslesmeYok(boolean consent, long count, long active) {
        DonorProfile a = donor(1, "Elazığ", consent);
        approvedDonations(1, count);
        lenient().when(matches.countFor(1L, MatchStatus.ACTIVE)).thenReturn(active);

        assertEquals(0, service.matchFor(a));

        verify(matches, never()).save(any());
    }

    @ParameterizedTest
    @CsvSource({"Malatya, true, false", "Elazığ, false, false", "Elazığ, true, true"})
    @DisplayName("Farklı şehir, izinsiz veya zaten eşleşmiş aday atlanır")
    void matchFor_whenAdayUygunDegil_atlanir(String city, boolean consent, boolean exists) {
        DonorProfile a = donor(1, "Elazığ", true);
        DonorProfile b = donor(2, city, consent);
        approvedDonations(1, 2);
        approvedDonations(2, 2);
        when(donors.findAll()).thenReturn(List.of(b));
        lenient().when(matches.existsByDonor1IdAndDonor2Id(1L, 2L)).thenReturn(exists);

        assertEquals(0, service.matchFor(a));

        verify(matches, never()).save(any());
    }

    @Test
    @DisplayName("Eşleşme isteği giriş yapan bağışçıyla çalışır")
    void match_whenIstendi_kendiProfiliyleArar() {
        me(donor(1, "Elazığ", false));

        assertEquals(0, service.match("a@test.com"));
    }

    @Test
    @DisplayName("Yalnızca bekleyen ve aktif eşleşmeler listelenir")
    void list_whenFarkliDurumlar_yalnizcaBekleyenVeAktif() {
        me(donor(1, "Elazığ", true));
        BrotherhoodMatch pending = new BrotherhoodMatch(1L, 2L);
        BrotherhoodMatch active = new BrotherhoodMatch(1L, 2L);
        active.changeStatus(MatchStatus.ACTIVE);
        BrotherhoodMatch ended = new BrotherhoodMatch(1L, 2L);
        ended.changeStatus(MatchStatus.ENDED);
        when(matches.findByDonor1IdOrDonor2Id(1L, 1L)).thenReturn(List.of(pending, active, ended));
        DonorProfile partner = donor(2, "Elazığ", true);
        when(donors.findById(2L)).thenReturn(Optional.of(partner));

        List<BrotherView> result = service.list("a@test.com");

        assertEquals(List.of(MatchStatus.PENDING, MatchStatus.ACTIVE),
                result.stream().map(BrotherView::status).toList());
        assertEquals("Bağışçı 2", result.getFirst().fullName());
    }

    private void locked(DonorProfile a, DonorProfile b) {
        when(donors.findLockedById(1L)).thenReturn(Optional.of(a));
        when(donors.findLockedById(2L)).thenReturn(Optional.of(b));
    }

    @Test
    @DisplayName("Kabul edilince onay işaretlenir")
    void accept_whenSartlarSaglaniyor_onaylanir() {
        DonorProfile a = me(donor(1, "Elazığ", true));
        BrotherhoodMatch m = stored(MatchStatus.PENDING);
        locked(a, donor(2, "Elazığ", true));
        approvedDonations(1, 2);
        approvedDonations(2, 2);

        assertEquals(MatchStatus.PENDING, service.accept("a@test.com", 9L));
        assertTrue(m.approvedBy(1L));
    }

    @ParameterizedTest
    @CsvSource({"false, true, Elazığ", "true, false, Elazığ", "true, true, Malatya"})
    @DisplayName("Şartlar bozulduysa kabul edilemez")
    void accept_whenSartBozuk_hataFirlatir(boolean first, boolean second, String city) {
        DonorProfile a = me(donor(1, "Elazığ", first));
        BrotherhoodMatch m = stored(MatchStatus.PENDING);
        locked(a, donor(2, city, second));
        approvedDonations(1, 2);
        approvedDonations(2, 2);

        assertError("Kardeşlik şartları sağlanmıyor", () -> service.accept("a@test.com", 9L));
        assertFalse(m.approvedBy(1L));
    }

    @Test
    @DisplayName("Bekleyen teklif reddedilir")
    void reject_whenBekliyor_reddedilir() {
        me(donor(1, "Elazığ", true));
        stored(MatchStatus.PENDING);

        assertEquals(MatchStatus.REJECTED, service.reject("a@test.com", 9L));
    }

    @Test
    @DisplayName("Aktif kardeşlik sonlandırılır")
    void end_whenAktif_sonlanir() {
        me(donor(1, "Elazığ", true));
        stored(MatchStatus.ACTIVE);

        assertEquals(MatchStatus.ENDED, service.end("a@test.com", 9L));
    }

    @Test
    @DisplayName("Başkasının eşleşmesi bulunamaz")
    void end_whenTarafDegil_hataFirlatir() {
        me(donor(3, "Elazığ", true));
        stored(MatchStatus.ACTIVE);

        assertError("Eşleşme bulunamadı", () -> service.end("a@test.com", 9L));
    }

    @Test
    @DisplayName("Yanlış durumdaki eşleşmede işlem yapılamaz")
    void end_whenAktifDegil_hataFirlatir() {
        me(donor(1, "Elazığ", true));
        stored(MatchStatus.PENDING);

        assertError("Bu işlem şu an yapılamaz", () -> service.end("a@test.com", 9L));
    }

    private DonorProfile alertingDonor(LocalDateTime last, MatchStatus... statuses) {
        DonorProfile a = me(donor(1, "Elazığ", true));
        when(donors.findLockedById(1L)).thenReturn(Optional.of(a));
        lenient().when(a.getLastBrotherAlertAt()).thenReturn(last);
        List<BrotherhoodMatch> list = new ArrayList<>();
        long partner = 2;
        for (MatchStatus status : statuses) {
            BrotherhoodMatch m = new BrotherhoodMatch(1L, partner++);
            m.changeStatus(status);
            list.add(m);
        }
        when(matches.findByDonor1IdOrDonor2Id(1L, 1L)).thenReturn(list);
        return a;
    }

    @ParameterizedTest
    @ValueSource(ints = {-1, 25})
    @DisplayName("Aktif kardeşlere bildirim gider (ilk kez veya 24 saat sonra)")
    void alert_whenAktifKardesVar_yalnizcaOnlaraBildirir(int hoursAgo) {
        DonorProfile a = alertingDonor(hoursAgo < 0 ? null : LocalDateTime.now().minusHours(hoursAgo),
                MatchStatus.ACTIVE, MatchStatus.PENDING);
        DonorProfile brother = donor(2, "Elazığ", true);
        when(donors.findById(2L)).thenReturn(Optional.of(brother));

        assertEquals(1, service.alert("a@test.com"));

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notifications).save(captor.capture());
        assertEquals(102L, captor.getValue().getUserId());
        assertEquals("Kan kardeşin Bağışçı 1 acil destek istiyor", captor.getValue().getMessage());
        verify(a).markBrotherAlert(any());
    }

    @Test
    @DisplayName("24 saat dolmadan ikinci bildirim gönderilemez")
    void alert_when24SaatDolmadi_hataFirlatir() {
        DonorProfile a = alertingDonor(LocalDateTime.now().minusHours(23), MatchStatus.ACTIVE);

        assertError("24 saatte yalnızca bir bildirim gönderebilirsin",
                () -> service.alert("a@test.com"));
        verifyNoInteractions(notifications);
        verify(a, never()).markBrotherAlert(any());
    }

    @Test
    @DisplayName("Aktif kardeşi olmayan bildirim gönderemez")
    void alert_whenAktifKardesYok_hataFirlatir() {
        alertingDonor(null, MatchStatus.PENDING, MatchStatus.ENDED);

        assertError("Aktif kan kardeşin yok", () -> service.alert("a@test.com"));
        verifyNoInteractions(notifications);
    }
}
