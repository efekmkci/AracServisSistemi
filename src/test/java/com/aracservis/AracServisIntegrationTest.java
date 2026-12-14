package com.aracservis;

import com.aracservis.model.Admin;
import com.aracservis.model.Appointment;
import com.aracservis.model.BaseUser;
import com.aracservis.model.Customer;
import com.aracservis.model.Role;
import com.aracservis.model.ServiceStaff;
import com.aracservis.model.WorkOrder;
import com.aracservis.pattern.builder.WorkOrderBuilder;
import com.aracservis.pattern.factory.UserFactory;
import com.aracservis.pattern.singleton.DatabaseManager;
import com.aracservis.pattern.strategy.DiscountedPricing;
import com.aracservis.pattern.strategy.PricingContext;
import com.aracservis.pattern.strategy.StandardPricing;
import com.aracservis.pattern.strategy.UrgentPricing;
import com.aracservis.repository.MaintenanceHistoryRepository;
import com.aracservis.repository.NotificationRepository;
import com.aracservis.service.AppointmentService;
import com.aracservis.service.AuthService;
import com.aracservis.service.WorkOrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AracServisIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private AuthService authService;

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private WorkOrderService workOrderService;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private MaintenanceHistoryRepository maintenanceHistoryRepository;

    @Test
    void testSingletonDatabaseManagerAndFileCreated() {
        DatabaseManager m1 = DatabaseManager.getInstance();
        DatabaseManager m2 = DatabaseManager.getInstance();
        assertSame(m1, m2, "DatabaseManager tek örnek (Singleton) olmalıdır.");
        assertTrue(Files.exists(Path.of("servis.db")), "servis.db dosyası proje klasöründe otomatik oluşmalıdır.");
    }

    @Test
    void testFactoryCreatesCorrectSubclasses() {
        BaseUser c = UserFactory.createNewUser(Role.CUSTOMER, "Test Müşteri", "c@test.com", "hash", "05001112233");
        BaseUser s = UserFactory.createNewUser(Role.SERVICE_STAFF, "Test Personel", "s@test.com", "hash", "05001112234");
        BaseUser a = UserFactory.createNewUser(Role.ADMIN, "Test Admin", "a@test.com", "hash", "05001112235");

        assertInstanceOf(Customer.class, c);
        assertInstanceOf(ServiceStaff.class, s);
        assertInstanceOf(Admin.class, a);
    }

    @Test
    void testStatePatternBlocksInvalidTransitionAndAllowsValidFlow() {
        WorkOrder wo = WorkOrderBuilder.builder()
                .withVehicleId(1L)
                .withCustomerId(3L)
                .withServiceTypeId(1L)
                .withBasePrice(1000.0)
                .build();

        assertEquals("BEKLIYOR", wo.getStatus());

        // Geçersiz atlama: Bekliyor -> Teslim Edildi engellenmeli
        assertThrows(IllegalStateException.class, () -> wo.transitionTo("TESLIM_EDILDI"));
        assertThrows(IllegalStateException.class, () -> wo.transitionTo("TAMAMLANDI"));

        // Geçerli akış
        wo.transitionTo("ISLEME_ALINDI");
        assertEquals("ISLEME_ALINDI", wo.getStatus());
        wo.transitionTo("BAKIM_DEVAM_EDIYOR");
        assertEquals("BAKIM_DEVAM_EDIYOR", wo.getStatus());
        wo.transitionTo("TAMAMLANDI");
        assertEquals("TAMAMLANDI", wo.getStatus());
        wo.transitionTo("TESLIM_EDILDI");
        assertEquals("TESLIM_EDILDI", wo.getStatus());

        // Teslim edildikten sonra başka duruma geçilemez
        assertThrows(IllegalStateException.class, () -> wo.transitionTo("IPTAL_EDILDI"));
    }

    @Test
    void testStrategyPatternCalculations() {
        assertEquals(1500.0, new PricingContext(new StandardPricing()).executeCalculation(1000.0, 500.0));
        assertEquals(1750.0, new PricingContext(new UrgentPricing()).executeCalculation(1000.0, 500.0));
        assertEquals(1350.0, new PricingContext(new DiscountedPricing()).executeCalculation(1000.0, 500.0));
    }

    @Test
    void testRoleBasedAuthAndSeedDataEndpoints() {
        // Demo müşteri ile giriş
        Map<String, Object> customerLogin = authService.login("musteri@aracservis.com", "musteri123");
        String customerToken = (String) customerLogin.get("token");

        HttpHeaders custHeaders = new HttpHeaders();
        custHeaders.set("X-Auth-Token", customerToken);

        // Müşteri yönetici paneline erişememeli (403 Forbidden)
        ResponseEntity<Map> forbiddenResp = restTemplate.exchange(
                "/api/admin/dashboard", HttpMethod.GET, new HttpEntity<>(custHeaders), Map.class);
        assertEquals(HttpStatus.FORBIDDEN, forbiddenResp.getStatusCode());

        // Demo yönetici ile giriş ve dashboard erişimi (200 OK)
        Map<String, Object> adminLogin = authService.login("admin@aracservis.com", "admin123");
        HttpHeaders adminHeaders = new HttpHeaders();
        adminHeaders.set("X-Auth-Token", (String) adminLogin.get("token"));

        ResponseEntity<Map> okResp = restTemplate.exchange(
                "/api/admin/dashboard", HttpMethod.GET, new HttpEntity<>(adminHeaders), Map.class);
        assertEquals(HttpStatus.OK, okResp.getStatusCode());
        assertNotNull(okResp.getBody());
        assertNotNull(okResp.getBody().get("stats"));
    }

    @Test
    void testDuplicateAppointmentBlockedAndObserverWorks() {
        Map<String, Object> custLogin = authService.login("musteri@aracservis.com", "musteri123");
        BaseUser customer = (BaseUser) custLogin.get("user");
        Map<String, Object> staffLogin = authService.login("personel@aracservis.com", "personel123");
        BaseUser staff = (BaseUser) staffLogin.get("user");

        LocalDate testDate = LocalDate.now().plusDays(40);
        Appointment created = appointmentService.createAppointment(customer, 1L, 1L, testDate, "Test randevu");
        assertNotNull(created.getId());

        // Aynı araç + aynı tarih çakışma kontrolü
        assertThrows(RuntimeException.class, () ->
                appointmentService.createAppointment(customer, 1L, 2L, testDate, "Çakışan randevu"));

        int notifBefore = notificationRepository.findByUserId(customer.getId()).size();
        WorkOrder wo = workOrderService.createFromAppointment(created.getId(), staff, "URGENT", 200.0, "Acil işlem");
        assertEquals("URGENT", wo.getPricingType());
        assertTrue(wo.getTotalPrice() > wo.getBasePrice());

        workOrderService.transitionStatus(wo.getId(), "ISLEME_ALINDI", staff, "İşleme alındı");
        int notifAfter = notificationRepository.findByUserId(customer.getId()).size();
        assertTrue(notifAfter > notifBefore, "Observer deseni müşteriye otomatik bildirim eklemelidir.");
        assertFalse(maintenanceHistoryRepository.findByVehicleId(1L).isEmpty(), "Observer bakım geçmişini güncellemelidir.");

        // Test verisini temiz bırakmak için iptal edelim
        workOrderService.transitionStatus(wo.getId(), "IPTAL_EDILDI", staff, "Otomatik test temizliği");
    }
}
