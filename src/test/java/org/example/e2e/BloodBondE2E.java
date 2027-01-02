package org.example.e2e;

import org.example.entity.*;
import org.example.enums.*;
import org.example.support.DatabaseTest;
import org.junit.jupiter.api.*;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.openqa.selenium.*;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Uygulamayı kendisi başlatır, Chrome'u açar ve tüm modülleri ekrandan dener.
 * Tarayıcıyı gizlemek için: -Dheadless=true
 */
@Tag("e2e")
@Tag("postgres")
class BloodBondE2E extends DatabaseTest {
    @LocalServerPort int port;
    private WebDriver driver;
    private WebDriverWait wait;
    private Path downloads;

    @BeforeEach
    void setUp() throws IOException {
        downloads = Files.createTempDirectory("bloodbond-e2e");
        ChromeOptions options = new ChromeOptions();
        if (Boolean.getBoolean("headless") || System.getenv("CI") != null) {
            options.addArguments("--headless=new");
        }
        options.addArguments("--window-size=1600,1000", "--disable-gpu",
                "--no-sandbox", "--disable-dev-shm-usage");
        options.setExperimentalOption("prefs", Map.of(
                "download.default_directory", downloads.toString(),
                "download.prompt_for_download", false));
        driver = new ChromeDriver(options);
        wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        wait.ignoring(StaleElementReferenceException.class)
                .ignoring(ElementNotInteractableException.class)
                .ignoring(ElementClickInterceptedException.class);
    }

    @AfterEach
    void tearDown() {
        if (driver != null) driver.quit();
    }

    // ---------------------------------------------------------------- Ortak adımlar

    private void open() {
        driver.get("http://localhost:" + port + "/");
    }

    private void submitLogin(String email, String password) {
        type("#loginEmail", email);
        type("#loginPassword", password);
        click("#loginForm button.primary");
    }

    /** Sayfayı baştan açıp giriş yapar. */
    private void login(String email) {
        open();
        submitLogin(email, PASSWORD);
        // Karşılama yazısı girişten önce de sayfada olduğu için panel verisi beklenir
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("#page-dashboard .live .stat")));
    }

    private void goTo(String page) {
        click("#nav button[data-page='" + page + "']");
        wait.until(ExpectedConditions.visibilityOfElementLocated(
                By.cssSelector("#page-" + page + " .live > *")));
    }

    private void click(String css) {
        wait.until(d -> {
            d.findElement(By.cssSelector(css)).click();
            return true;
        });
    }

    private void type(String css, String text) {
        WebElement e = wait.until(ExpectedConditions.visibilityOfElementLocated(By.cssSelector(css)));
        e.clear();
        e.sendKeys(text);
    }

    /** Tarih alanları tarayıcı diline bağlı olduğu için değer doğrudan atanır. */
    private void setValue(String css, Object value) {
        WebElement e = wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector(css)));
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].value = arguments[1]", e, value.toString());
    }

    private void select(String css, Object value) {
        new Select(wait.until(ExpectedConditions.presenceOfElementLocated(By.cssSelector(css))))
                .selectByValue(value.toString());
    }

    private String text(String css) {
        return driver.findElement(By.cssSelector(css)).getDomProperty("textContent");
    }

    private void waitText(String css, String expected) {
        wait.until(d -> text(css).contains(expected));
    }

    private void waitGone(String css) {
        wait.until(ExpectedConditions.invisibilityOfElementLocated(By.cssSelector(css)));
    }

    private void waitToast(String expected) {
        wait.withMessage(() -> "Beklenen mesaj: " + expected + ", görülen: " + text("#toast"));
        waitText("#toast", expected);
        wait.withMessage(() -> null);
    }

    private boolean visible(String css) {
        List<WebElement> found = driver.findElements(By.cssSelector(css));
        return !found.isEmpty() && found.getFirst().isDisplayed();
    }

    private Alert dialog() {
        return wait.until(ExpectedConditions.alertIsPresent());
    }

    private void answerPrompt(String answer) {
        Alert a = dialog();
        a.sendKeys(answer);
        a.accept();
    }

    private static String path(String path) {
        return "[data-path='" + path + "']";
    }

    private Hospital firat() {
        return hospital("h@test.com", "Fırat", "Elazığ");
    }

    private DonorProfile aDonor(String email) {
        return donor(email, BloodGroup.A_POS, "Elazığ", false);
    }

    private DonorProfile experiencedDonor(String email, Hospital h) {
        DonorProfile d = donor(email, BloodGroup.A_POS, "Elazığ", true);
        approvedDonation(d, h, 100);
        approvedDonation(d, h, 200);
        return d;
    }

    private Long single(String table) {
        return jdbc.queryForObject("SELECT id FROM " + table, Long.class);
    }

    private String statusOf(String table) {
        return jdbc.queryForObject("SELECT status FROM " + table, String.class);
    }

    // ---------------------------------------------------------------- 1. Kayıt ve giriş

    @Nested
    @DisplayName("1. Kayıt ve giriş")
    class Account {

        private void fillRegistration(String email, String password) {
            open();
            click("a[onclick^='showRegister']");
            type("#registerForm [name='firstName']", "Ada");
            type("#registerForm [name='lastName']", "Yilmaz");
            setValue("#registerForm [name='birthDate']", "1999-05-10");
            type("#registerForm [name='phone']", "05551112233");
            new Select(driver.findElement(By.cssSelector("#registerForm [name='blood']")))
                    .selectByVisibleText("0+");
            type("#registerForm [name='weight']", "62");
            type("#registerForm [name='city']", "Elazig");
            type("#registerForm [name='email']", email);
            type("#registerForm [name='password']", password);
            click("#registerForm input[type='checkbox'][required]");
            click("#registerForm button.primary");
        }

        @Test
        @DisplayName("Bağışçı kayıt olur ve panele girer")
        void shouldRegisterDonor() {
            fillRegistration("ada@test.com", PASSWORD);

            waitText("#welcome", "Merhaba, Ada Yilmaz");
            assertEquals("O_POS",
                    jdbc.queryForObject("SELECT blood_group FROM donor_profiles", String.class));
        }

        @Test
        @DisplayName("Zayıf şifreyle kayıt gönderilmez")
        void shouldBlockWeakPassword() {
            fillRegistration("ada@test.com", "zayifsifre");

            WebElement password = driver.findElement(By.cssSelector("#registerForm [name='password']"));
            assertEquals("false", String.valueOf(((JavascriptExecutor) driver)
                    .executeScript("return arguments[0].checkValidity()", password)));
            assertEquals(0, count("users"));
        }

        @Test
        @DisplayName("Aynı e-postayla ikinci kayıt reddedilir")
        void shouldRejectDuplicateEmail() {
            aDonor("ada@test.com");

            fillRegistration("ada@test.com", PASSWORD);

            waitToast("Bu e-posta zaten kayıtlı");
            assertEquals(1, count("users"));
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource({"d@test.com, Yanlis123!", "yok@test.com, Test12345!"})
        @DisplayName("Yanlış şifre veya bilinmeyen kullanıcı giremez")
        void shouldRejectWrongCredentials(String email, String password) {
            aDonor("d@test.com");
            open();

            submitLogin(email, password);

            waitToast("E-posta veya şifre hatalı");
            assertFalse(visible("#app"));
        }

        @Test
        @DisplayName("Çıkış yapınca giriş ekranı gelir")
        void shouldLogout() {
            aDonor("d@test.com");
            login("d@test.com");

            click("button[onclick='logout()']");

            wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("loginForm")));
            assertFalse(visible("#app"));
        }

        @Test
        @DisplayName("Çıkıştan sonra sayfa yenilenmeden tekrar giriş yapılır")
        void shouldLoginAgainAfterLogout() {
            aDonor("d@test.com");
            login("d@test.com");
            click("button[onclick='logout()']");

            submitLogin("d@test.com", PASSWORD);

            // Panel yalnızca giriş eksiksiz tamamlanınca yeniden yüklenir
            wait.until(ExpectedConditions.visibilityOfElementLocated(
                    By.cssSelector("#page-dashboard .live .stat")));
        }
    }

    // ---------------------------------------------------------------- 2. Menü ve panel

    @Nested
    @DisplayName("2. Rol menüleri ve genel bakış")
    class MenuAndDashboard {

        @ParameterizedTest(name = "{0}")
        @CsvSource(delimiter = '|', value = {
                "d@test.com | profile siblings donations emergency rewards campaigns | stock transfers staff reports hospital-donations",
                "h@test.com | stock transfers staff reports hospital-donations campaigns | profile siblings donations",
                "p@test.com | stock transfers reports hospital-donations campaigns | profile siblings donations staff"
        })
        @DisplayName("Her rol yalnızca kendi menülerini görür")
        void shouldShowMenuForRole(String email, String shown, String hidden) {
            Hospital h = firat();
            aDonor("d@test.com");
            staff("p@test.com", h, true, true, true);

            login(email);

            for (String page : shown.split(" ")) {
                assertTrue(visible("#nav [data-page='" + page + "']"), page);
            }
            for (String page : hidden.split(" ")) {
                assertFalse(visible("#nav [data-page='" + page + "']"), page);
            }
        }

        @Test
        @DisplayName("Bağışçı panelinde seviye ve onaylı bağış sayısı görünür")
        void shouldShowDonorSummary() {
            Hospital h = firat();
            experiencedDonor("d@test.com", h);

            login("d@test.com");

            waitText("#page-dashboard .live", "Başlangıç");
            waitText("#page-dashboard .live", "Onaylı bağış2");
        }

        @Test
        @DisplayName("Hastane panelinde stok ve açık talep sayısı görünür")
        void shouldShowHospitalSummary() {
            stock(firat(), BloodGroup.A_POS, 7, 10);

            login("h@test.com");

            waitText("#page-dashboard .live", "Stoktaki ünite7");
            waitText("#page-dashboard .live", "Açık talep0");
        }
    }

    // ---------------------------------------------------------------- 3. Profil

    @Nested
    @DisplayName("3. Sağlık profili")
    class Profile {

        @Test
        @DisplayName("Profil güncellenir")
        void shouldUpdateProfile() {
            aDonor("d@test.com");
            login("d@test.com");
            goTo("profile");

            type("#page-profile [name='city']", "Malatya");
            click("#page-profile [name='brotherhoodConsent']");
            click("form[data-form='profile'] button");

            waitToast("Kaydedildi");
            assertEquals("Malatya",
                    jdbc.queryForObject("SELECT city FROM donor_profiles", String.class));
        }

        @Test
        @DisplayName("Geçersiz kiloyla profil kaydedilmez")
        void shouldRejectInvalidWeight() {
            aDonor("d@test.com");
            login("d@test.com");
            goTo("profile");

            type("#page-profile [name='weightKg']", "0");
            click("form[data-form='profile'] button");

            waitToast("İstek reddedildi");
            assertEquals(70,
                    jdbc.queryForObject("SELECT weight_kg FROM donor_profiles", Integer.class));
        }
    }

    // ---------------------------------------------------------------- 4. Randevu

    @Nested
    @DisplayName("4. Bağış randevusu")
    class Appointment {
        private Hospital hospital;
        private DonorProfile donor;
        private final LocalDateTime slot = LocalDate.now().plusDays(3).atTime(10, 0);

        @BeforeEach
        void data() {
            hospital = firat();
            donor = aDonor("d@test.com");
        }

        private void book() {
            login("d@test.com");
            goTo("donations");
            setValue("#page-donations [name='appointmentAt']", slot);
            click("#page-donations [name='healthConfirmed']");
            click("form[data-form='appointment'] button");
        }

        @Test
        @DisplayName("Randevu alınır")
        void shouldBookAppointment() {
            book();

            waitToast("Kaydedildi");
            waitText("#page-donations .live", "Bekliyor");
        }

        @Test
        @DisplayName("İptalden vazgeçilirse randevu kalır, onaylanırsa iptal edilir")
        void shouldCancelAppointment() {
            Long id = donation(donor, hospital, slot).getId();
            login("d@test.com");
            goTo("donations");

            click(path("donations/" + id + "/cancel"));
            dialog().dismiss();
            assertEquals("PENDING", statusOf("blood_donations"));

            click(path("donations/" + id + "/cancel"));
            dialog().accept();
            waitToast("İşlem tamam");
            assertEquals("CANCELLED", statusOf("blood_donations"));
        }

        @Test
        @DisplayName("Bekleyen randevu varken yenisi alınamaz")
        void shouldRejectSecondPendingAppointment() {
            donation(donor, hospital, slot.plusDays(1));

            book();

            waitToast("Bekleyen bir randevun var");
            assertEquals(1, count("blood_donations"));
        }

        @Test
        @DisplayName("Son bağıştan 90 gün geçmeden randevu alınamaz")
        void shouldRejectWithinNinetyDays() {
            approvedDonation(donor, hospital, 10);

            book();

            waitToast("Son bağıştan en az 90 gün geçmeli");
        }

        @ParameterizedTest(name = "{1}")
        @CsvSource({
                "UPDATE donor_profiles SET weight_kg = 45, Kilo en az 50 olmalı",
                "UPDATE donor_profiles SET birth_date = CURRENT_DATE, Yaş 18-65 arasında olmalı"
        })
        @DisplayName("Uygunluk şartını sağlamayan randevu alamaz")
        void shouldRejectIneligibleDonor(String update, String message) {
            jdbc.update(update);

            book();

            waitToast(message);
            assertEquals(0, count("blood_donations"));
        }

        @Test
        @DisplayName("Dolu saate randevu alınamaz")
        void shouldRejectTakenSlot() {
            donation(aDonor("baska@test.com"), hospital, slot);

            book();

            waitToast("Bu saat dolu");
            assertEquals(1, count("blood_donations"));
        }
    }

    // ---------------------------------------------------------------- 5. Bağış onayı

    @Nested
    @DisplayName("5. Bağış onayı ve reddi")
    class Verification {
        private Hospital hospital;
        private DonorProfile donor;

        @BeforeEach
        void data() {
            hospital = firat();
            donor = aDonor("d@test.com");
        }

        private Long openPending(LocalDateTime at) {
            Long id = donation(donor, hospital, at).getId();
            login("h@test.com");
            goTo("hospital-donations");
            return id;
        }

        @Test
        @DisplayName("Onaylanan bağış stoğa eklenir")
        void shouldApproveDonation() {
            Long id = openPending(LocalDate.now().atStartOfDay());

            click(path("hospital/donations/" + id + "/approve"));
            answerPrompt("A+");

            waitToast("İşlem tamam");
            assertEquals("APPROVED", statusOf("blood_donations"));
            goTo("stock");
            waitText("#page-stock .live", "A+");
        }

        @ParameterizedTest(name = "{0}")
        @CsvSource({"xx, Geçerli bir kan grubu gir", "B+, Test edilen kan grubu profille uyuşmuyor"})
        @DisplayName("Hatalı kan grubuyla onaylanmaz")
        void shouldRejectWrongBloodGroup(String answer, String message) {
            Long id = openPending(LocalDate.now().atStartOfDay());

            click(path("hospital/donations/" + id + "/approve"));
            answerPrompt(answer);

            waitToast(message);
            assertEquals("PENDING", statusOf("blood_donations"));
        }

        @Test
        @DisplayName("Randevu gününden önce onaylanmaz")
        void shouldNotApproveBeforeAppointmentDay() {
            Long id = openPending(LocalDate.now().plusDays(2).atTime(10, 0));

            click(path("hospital/donations/" + id + "/approve"));
            answerPrompt("A+");

            waitToast("Bağış randevu gününden önce onaylanamaz");
        }

        @Test
        @DisplayName("Gerekçeyle reddedilir; bağışçı gerekçeyi görür")
        void shouldRejectWithReason() {
            Long id = openPending(LocalDate.now().plusDays(2).atTime(10, 0));

            click(path("hospital/donations/" + id + "/reject"));
            answerPrompt("Tansiyon");
            waitToast("İşlem tamam");

            login("d@test.com");
            goTo("donations");
            waitText("#page-donations .live", "Reddedildi: Tansiyon");
        }

        @Test
        @DisplayName("Gerekçe girilmezse reddedilmez")
        void shouldKeepPendingWithoutReason() {
            Long id = openPending(LocalDate.now().plusDays(2).atTime(10, 0));

            click(path("hospital/donations/" + id + "/reject"));
            dialog().accept();

            assertEquals("PENDING", statusOf("blood_donations"));
        }
    }

    // ---------------------------------------------------------------- 6. Stok

    @Nested
    @DisplayName("6. Kan stokları")
    class Stock {

        private String openStock() {
            Long id = stock(firat(), BloodGroup.A_POS, 3, 10).getId();
            login("h@test.com");
            goTo("stock");
            return path("hospital/stock/" + id + "/remove");
        }

        @Test
        @DisplayName("Stok çıkışı yapılır")
        void shouldRemoveStock() {
            String out = openStock();

            click(out);
            answerPrompt("2");
            answerPrompt("Bozulma");

            waitToast("İşlem tamam");
            assertEquals(1, jdbc.queryForObject("SELECT units FROM blood_stocks", Integer.class));
        }

        @ParameterizedTest(name = "miktar={0}")
        @CsvSource({"0, Bozulma, Geçerli bir miktar gir", "abc, Bozulma, Geçerli bir miktar gir",
                "9, Bozulma, Stok yetersiz"})
        @DisplayName("Geçersiz miktar reddedilir")
        void shouldRejectInvalidAmount(String units, String reason, String message) {
            click(openStock());
            answerPrompt(units);
            if (message.equals("Stok yetersiz")) answerPrompt(reason);

            waitToast(message);
            assertEquals(0, count("stock_movements"));
        }

        @Test
        @DisplayName("Gerekçesiz çıkış yapılmaz")
        void shouldRequireReason() {
            click(openStock());
            answerPrompt("1");
            answerPrompt(" ");

            waitToast("Gerekçe zorunlu");
            assertEquals(0, count("stock_movements"));
        }
    }

    // ---------------------------------------------------------------- 7. Talep ve acil

    @Nested
    @DisplayName("7. Kan talepleri ve acil çağrı")
    class Requests {

        @BeforeEach
        void data() {
            firat();
            aDonor("d@test.com");
        }

        private Long createRequest(boolean emergency) {
            login("h@test.com");
            goTo("emergency");
            if (emergency) click("#page-emergency [name='emergency']");
            click("form[data-form='request'] button");
            waitToast("Kaydedildi");
            return single("blood_requests");
        }

        private void respond(Long id, boolean canCome) {
            login("d@test.com");
            goTo("emergency");
            click(path("emergencies/" + id + "/respond?canCome=" + canCome));
        }

        private String responsesSeenByHospital(Long id) {
            login("h@test.com");
            goTo("emergency");
            click("[data-responses='" + id + "']");
            Alert alert = dialog();
            String message = alert.getText();
            alert.accept();
            return message;
        }

        @ParameterizedTest(name = "gelebilir={0}")
        @CsvSource({"true, gelebilir 05550000000", "false, gelemiyor"})
        @DisplayName("Bağışçı yanıtlar; telefon yalnızca gelebilecekse görünür")
        void shouldShowDonorResponse(boolean canCome, String expected) {
            Long id = createRequest(true);

            respond(id, canCome);
            waitToast("Yanıt kaydedildi");

            String seen = responsesSeenByHospital(id);
            assertTrue(seen.contains(expected), seen);
            assertEquals(canCome, seen.contains("05550000000"));
        }

        @Test
        @DisplayName("Aynı talebe ikinci kez yanıt verilemez")
        void shouldRejectSecondResponse() {
            Long id = createRequest(true);
            respond(id, true);
            waitToast("Yanıt kaydedildi");

            click(path("emergencies/" + id + "/respond?canCome=false"));

            waitToast("Bu talebe zaten yanıt verdin");
        }

        @Test
        @DisplayName("Acil olmayan talep bağışçıya görünmez, yanıt listesi alınamaz")
        void shouldHideNormalRequest() {
            Long id = createRequest(false);

            click("[data-responses='" + id + "']");
            waitToast("Acil talep bulunamadı");

            login("d@test.com");
            goTo("emergency");
            waitText("#page-emergency .live", "Kayıt yok");
        }

        @Test
        @DisplayName("Talep stoktan karşılanır")
        void shouldFulfillFromStock() {
            stock(hospitals.findAll().getFirst(), BloodGroup.A_POS, 1, 10);
            Long id = createRequest(false);

            click(path("hospital/requests/" + id + "/fulfill"));

            waitText("#page-emergency .live", "Karşılandı");
            assertEquals(0, jdbc.queryForObject("SELECT units FROM blood_stocks", Integer.class));
        }

        @Test
        @DisplayName("Stok yoksa karşılanmaz")
        void shouldNotFulfillWithoutStock() {
            Long id = createRequest(false);

            click(path("hospital/requests/" + id + "/fulfill"));

            waitToast("Stok yetersiz");
            assertEquals("PENDING", statusOf("blood_requests"));
        }

        @Test
        @DisplayName("Talep iptal edilir")
        void shouldCancelRequest() {
            Long id = createRequest(false);

            click(path("hospital/requests/" + id + "/cancel"));
            dialog().accept();

            waitGone(path("hospital/requests/" + id + "/cancel"));
            assertEquals("CANCELLED", statusOf("blood_requests"));
        }
    }

    // ---------------------------------------------------------------- 8. Transfer

    @Nested
    @DisplayName("8. Hastaneler arası transfer")
    class Transfers {
        private Hospital source;

        @BeforeEach
        void data() {
            source = hospital("a@test.com", "Kaynak", "Elazığ");
            hospital("b@test.com", "Hedef", "Elazığ");
        }

        private Long requestAndOpenAtSource() {
            login("b@test.com");
            goTo("transfers");
            select("#page-transfers [name='fromHospitalId']", source.getId());
            click("form[data-form='transfer'] button");
            waitToast("Kaydedildi");
            login("a@test.com");
            goTo("transfers");
            return single("blood_transfers");
        }

        @Test
        @DisplayName("Onaylanan transfer stoğu taşır")
        void shouldApproveTransfer() {
            stock(source, BloodGroup.A_POS, 2, 10);
            Long id = requestAndOpenAtSource();

            click(path("hospital/transfers/" + id + "/approve"));

            waitToast("İşlem tamam");
            assertEquals(2, count("blood_stocks"));
        }

        @Test
        @DisplayName("Transfer reddedilir")
        void shouldRejectTransfer() {
            Long id = requestAndOpenAtSource();

            click(path("hospital/transfers/" + id + "/reject"));

            waitText("#page-transfers .live", "Reddedildi");
        }

        @Test
        @DisplayName("Kaynakta stok yoksa onaylanmaz")
        void shouldNotApproveWithoutStock() {
            Long id = requestAndOpenAtSource();

            click(path("hospital/transfers/" + id + "/approve"));

            waitToast("Stok yetersiz");
            assertEquals("PENDING", statusOf("blood_transfers"));
        }
    }

    // ---------------------------------------------------------------- 9. Kan kardeşliği

    @Nested
    @DisplayName("9. Kan kardeşliği")
    class Brotherhood {

        private Long matched() {
            Hospital h = firat();
            experiencedDonor("ali@test.com", h);
            experiencedDonor("veli@test.com", h);
            login("ali@test.com");
            goTo("siblings");
            click(path("brotherhood/match"));
            waitText("#page-siblings .live", "veli");
            return single("brotherhood_matches");
        }

        private Long active() {
            Long id = matched();
            click(path("brotherhood/" + id + "/accept"));
            waitText("#page-siblings .live", "Karşı onay bekleniyor");
            login("veli@test.com");
            goTo("siblings");
            click(path("brotherhood/" + id + "/accept"));
            waitText("#page-siblings .live", "Aktif");
            return id;
        }

        @Test
        @DisplayName("İki taraf onaylayınca kardeşlik aktif olur")
        void shouldActivateAfterBothAccept() {
            active();

            assertEquals("ACTIVE", statusOf("brotherhood_matches"));
        }

        @Test
        @DisplayName("Teklif reddedilir")
        void shouldRejectOffer() {
            Long id = matched();

            click(path("brotherhood/" + id + "/reject"));

            waitText("#page-siblings .live", "Kayıt yok");
            assertEquals("REJECTED", statusOf("brotherhood_matches"));
        }

        @Test
        @DisplayName("Aktif kardeşlik sonlandırılır")
        void shouldEndBrotherhood() {
            Long id = active();

            click(path("brotherhood/" + id + "/end"));
            dialog().accept();

            waitText("#page-siblings .live", "Kayıt yok");
            assertEquals("ENDED", statusOf("brotherhood_matches"));
        }

        @Test
        @DisplayName("Acil bildirim kardeşe ulaşır ve 24 saatte bir kez gönderilir")
        void shouldSendAlertOncePerDay() {
            active();

            click(path("brotherhood/alert"));
            dialog().accept();
            waitToast("Bildirim gönderilen kan kardeşi sayısı: 1");

            click(path("brotherhood/alert"));
            dialog().accept();
            waitToast("24 saatte yalnızca bir bildirim gönderebilirsin");

            login("ali@test.com");
            goTo("notifications");
            waitText("#page-notifications .live", "veli acil destek istiyor");
        }

        @Test
        @DisplayName("Kardeşi olmayan acil bildirim gönderemez")
        void shouldNotAlertWithoutSibling() {
            donor("tek@test.com", BloodGroup.A_POS, "Elazığ", true);
            login("tek@test.com");
            goTo("siblings");

            click(path("brotherhood/alert"));
            dialog().accept();

            waitToast("Aktif kan kardeşin yok");
        }
    }

    // ---------------------------------------------------------------- 10. Kampanya

    @Nested
    @DisplayName("10. Kampanyalar")
    class Campaigns {

        @BeforeEach
        void data() {
            firat();
            aDonor("d@test.com");
        }

        private void create(LocalDate date, int capacity) {
            login("h@test.com");
            goTo("campaigns");
            type("#page-campaigns [name='title']", "Bahar");
            setValue("#page-campaigns [name='eventDate']", date);
            type("#page-campaigns [name='capacity']", String.valueOf(capacity));
            click("form[data-form='campaign'] button");
        }

        private String button(String method) {
            return path("campaigns/" + single("campaigns") + "/participation")
                    + "[data-method='" + method + "']";
        }

        private void openAsDonor(String email) {
            login(email);
            goTo("campaigns");
        }

        @Test
        @DisplayName("Kampanya oluşturulur; bağışçı katılır, ikinci kez katılamaz, ayrılır")
        void shouldJoinAndLeave() {
            create(LocalDate.now().plusDays(5), 10);
            waitToast("Kaydedildi");
            openAsDonor("d@test.com");

            click(button("POST"));
            waitToast("Kampanyaya katıldın");
            click(button("POST"));
            waitToast("Zaten katıldın");
            click(button("DELETE"));
            waitToast("Kampanyadan ayrıldın");
            click(button("DELETE"));
            waitToast("Bu kampanyaya katılmamışsın");

            assertEquals(0, count("campaign_participants"));
        }

        @Test
        @DisplayName("Kontenjan dolunca katılım reddedilir")
        void shouldRejectWhenFull() {
            aDonor("iki@test.com");
            create(LocalDate.now().plusDays(5), 1);
            waitToast("Kaydedildi");
            openAsDonor("d@test.com");
            click(button("POST"));
            waitToast("Kampanyaya katıldın");

            openAsDonor("iki@test.com");
            click(button("POST"));

            waitToast("Kontenjan dolu");
        }

        @Test
        @DisplayName("Geçmiş tarihli kampanya oluşturulmaz")
        void shouldRejectPastDate() {
            create(LocalDate.now().minusDays(1), 10);

            waitToast("İstek reddedildi");
            assertEquals(0, count("campaigns"));
        }
    }

    // ---------------------------------------------------------------- 11. Bildirim ve seviye

    @Nested
    @DisplayName("11. Bildirimler ve ödül seviyeleri")
    class NotificationsAndRewards {

        @Test
        @DisplayName("Acil çağrı bildirimi okundu işaretlenir")
        void shouldMarkNotificationRead() {
            firat();
            aDonor("d@test.com");
            login("h@test.com");
            goTo("emergency");
            click("#page-emergency [name='emergency']");
            click("form[data-form='request'] button");
            waitToast("Kaydedildi");

            login("d@test.com");
            goTo("notifications");
            waitText("#page-notifications .live", "Acil kan ihtiyacı: Fırat");
            String read = path("notifications/" + single("notifications") + "/read");
            click(read);

            waitGone(read);
            waitText("#page-notifications .live", "Okundu");
        }

        @ParameterizedTest(name = "{0} bağış -> {1}")
        @CsvSource({"0, Seviye yok", "1, Başlangıç", "5, Düzenli", "10, Kahraman"})
        @DisplayName("Bağış sayısına göre seviye gösterilir")
        void shouldShowLevel(int donationsCount, String level) {
            Hospital h = firat();
            DonorProfile d = aDonor("d@test.com");
            for (int i = 1; i <= donationsCount; i++) approvedDonation(d, h, i * 100);

            login("d@test.com");
            goTo("rewards");

            assertEquals(level, text("#page-rewards .reward-num"));
        }
    }

    // ---------------------------------------------------------------- 12. Rapor

    @Nested
    @DisplayName("12. Raporlar")
    class Reports {

        private void report(LocalDate from, LocalDate to) {
            stock(firat(), BloodGroup.A_POS, 4, 10);
            login("h@test.com");
            goTo("reports");
            setValue("#page-reports [name='from']", from);
            setValue("#page-reports [name='to']", to);
            click("form[data-form='report'] button");
        }

        @Test
        @DisplayName("Rapor tabloda gösterilir ve CSV indirilir")
        void shouldShowTableAndDownloadCsv() {
            report(LocalDate.now().minusDays(1), LocalDate.now());
            waitText("#reportOut", "Güncel stok");

            click("#page-reports [name='csv']");
            click("form[data-form='report'] button");

            wait.until(d -> Files.exists(downloads.resolve("rapor.csv")));
        }

        @Test
        @DisplayName("Başlangıç bitişten sonraysa uyarı verilir")
        void shouldRejectReversedRange() {
            report(LocalDate.now(), LocalDate.now().minusDays(1));

            waitToast("Başlangıç tarihi bitişten sonra olamaz");
        }
    }

    // ---------------------------------------------------------------- 13. Personel

    @Nested
    @DisplayName("13. Personel ve yetkiler")
    class Staff {

        private void add(String email) {
            login("h@test.com");
            goTo("staff");
            type("#page-staff [name='email']", email);
            type("#page-staff [name='password']", PASSWORD);
            click("#page-staff [name='canManageStock']");
            click("form[data-form='staff'] button");
        }

        @Test
        @DisplayName("Stok yetkili personel eklenir ve stok çıkışı yapar")
        void shouldAddStockStaff() {
            Long stockId = stock(firat(), BloodGroup.A_POS, 2, 10).getId();
            add("personel@test.com");
            waitToast("Kaydedildi");

            login("personel@test.com");
            goTo("stock");
            click(path("hospital/stock/" + stockId + "/remove"));
            answerPrompt("1");
            answerPrompt("Bozulma");

            waitToast("İşlem tamam");
        }

        @Test
        @DisplayName("Aynı e-postayla personel eklenemez")
        void shouldRejectDuplicateStaff() {
            firat();
            aDonor("d@test.com");

            add("d@test.com");

            waitToast("Bu e-posta zaten kayıtlı");
            assertEquals(0, count("hospital_staff"));
        }

        @Test
        @DisplayName("Yetkisiz personel bağış kayıtlarını ve transferi göremez, stok çıkışı yapamaz")
        void shouldBlockStaffWithoutPermission() {
            Hospital h = firat();
            Long stockId = stock(h, BloodGroup.A_POS, 2, 10).getId();
            Long donationId = donation(aDonor("d@test.com"), h, LocalDate.now().atStartOfDay()).getId();
            staff("p@test.com", h, false, false, false);
            login("p@test.com");

            goTo("hospital-donations");
            waitText("#page-hospital-donations .live", "Bu işlem için yetkin yok");
            assertFalse(visible(path("hospital/donations/" + donationId + "/approve")));

            goTo("stock");
            click(path("hospital/stock/" + stockId + "/remove"));
            answerPrompt("1");
            answerPrompt("x");
            waitToast("Bu işlem için yetkin yok");

            goTo("transfers");
            waitText("#page-transfers .live", "Bu işlem için yetkin yok");
        }
    }
}
