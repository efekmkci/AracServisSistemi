package com.aracservis;

import com.aracservis.model.Admin;
import com.aracservis.model.Appointment;
import com.aracservis.model.BaseUser;
import com.aracservis.model.Customer;
import com.aracservis.model.MaintenanceHistory;
import com.aracservis.model.Role;
import com.aracservis.model.ServiceStaff;
import com.aracservis.model.ServiceType;
import com.aracservis.model.Vehicle;
import com.aracservis.model.WorkOrder;
import com.aracservis.pattern.builder.WorkOrderBuilder;
import com.aracservis.pattern.factory.UserFactory;
import com.aracservis.pattern.observer.WorkOrderObserver;
import com.aracservis.pattern.observer.WorkOrderSubject;
import com.aracservis.pattern.singleton.DatabaseManager;
import com.aracservis.pattern.strategy.DiscountedPricing;
import com.aracservis.pattern.strategy.PricingContext;
import com.aracservis.pattern.strategy.StandardPricing;
import com.aracservis.pattern.strategy.UrgentPricing;
import com.aracservis.repository.AppointmentRepository;
import com.aracservis.repository.MaintenanceHistoryRepository;
import com.aracservis.repository.NotificationRepository;
import com.aracservis.repository.UserRepository;
import com.aracservis.service.AdminService;
import com.aracservis.service.AppointmentService;
import com.aracservis.service.AuthService;
import com.aracservis.service.VehicleService;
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
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class AracServisIntegrationTest {

    @Autowired
    private TestRestTemplate restTemplate;

    @Autowired
    private AuthService authService;

    @Autowired
    private VehicleService vehicleService;

    @Autowired
    private AdminService adminService;

    @Autowired
    private AppointmentService appointmentService;

    @Autowired
    private WorkOrderService workOrderService;

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private MaintenanceHistoryRepository maintenanceHistoryRepository;

    @Autowired
    private AppointmentRepository appointmentRepository;

    @Autowired
    private UserRepository userRepository;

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
        while (appointmentRepository.existsActiveByVehicleAndDate(1L, testDate)) {
            testDate = testDate.plusDays(1);
        }
        LocalDate conflictDate = testDate;
        Appointment created = appointmentService.createAppointment(customer, 1L, 1L, testDate, "Test randevu");
        assertNotNull(created.getId());

        // Aynı araç + aynı tarih çakışma kontrolü
        assertThrows(RuntimeException.class, () ->
                appointmentService.createAppointment(customer, 1L, 2L, conflictDate, "Çakışan randevu"));

        int notifBefore = notificationRepository.findByUserId(customer.getId()).size();
        WorkOrder wo = workOrderService.createFromAppointment(created.getId(), staff, "URGENT", 200.0, "Acil işlem");
        assertEquals("URGENT", wo.getPricingType());
        assertTrue(wo.getTotalPrice() > wo.getBasePrice());

        workOrderService.transitionStatus(wo.getId(), "ISLEME_ALINDI", staff, "İşleme alındı");
        int notifAfter = notificationRepository.findByUserId(customer.getId()).size();
        assertTrue(notifAfter > notifBefore, "Observer deseni müşteriye otomatik bildirim eklemelidir.");
        assertFalse(maintenanceHistoryRepository.findByVehicleId(1L).isEmpty(), "Observer bakım geçmişini güncellemelidir.");

        // Fiyat güncellendiğinde maintenance_history tutarı da senkronize olmalı
        WorkOrder repriced = workOrderService.updatePricing(wo.getId(), "DISCOUNTED", 100.0, 2000.0, "İndirimli tarife", staff);
        assertEquals(1800.0, repriced.getTotalPrice());
        MaintenanceHistory syncedHistory = maintenanceHistoryRepository.findByVehicleId(1L).stream()
                .filter(h -> wo.getId().equals(h.getWorkOrderId()))
                .findFirst()
                .orElseThrow();
        assertEquals(1800.0, syncedHistory.getTotalCost());

        // Test verisini temiz bırakmak ve testlerin art arda çalışabilmesi için iptal edelim
        workOrderService.transitionStatus(wo.getId(), "IPTAL_EDILDI", staff, "Otomatik test temizliği");
        appointmentRepository.updateStatus(created.getId(), "IPTAL_EDILDI");
    }

    @Test
    void testAbstractClassesPolymorphismAndValidation() {
        // Abstract Class 1: BaseUser alt sınıfları polimorfik davranış ve doğrulama
        BaseUser customer = UserFactory.createNewUser(Role.CUSTOMER, "Emre Test", "emre.test@aracservis.com", "hash", "05001112233");
        BaseUser staff = UserFactory.createNewUser(Role.SERVICE_STAFF, "Usta Test", "usta.test@aracservis.com", "hash", "05001112234");
        BaseUser admin = UserFactory.createNewUser(Role.ADMIN, "Yönetici Test", "yonetici.test@aracservis.com", "hash", "05001112235");

        assertNotEquals(customer.getPermissions(), admin.getPermissions());
        assertTrue(admin.getPermissions().contains("STAFF_MANAGE"));
        assertTrue(staff.getPermissions().contains("WORKORDER_STATE_TRANSITION"));
        assertTrue(customer.getPermissions().contains("OWN_VEHICLE_MANAGE"));

        customer.setEmail("gecersiz-email");
        assertThrows(IllegalArgumentException.class, customer::validate);

        // Abstract Class 2: BaseEntity alt sınıfları doğrulama kuralları
        Vehicle invalidVehicle = new Vehicle(null, null, 1L, "AB", "Toyota", "Corolla", 2020, 10000);
        assertThrows(IllegalArgumentException.class, invalidVehicle::validate);

        Vehicle negativeMileageVehicle = new Vehicle(null, null, 1L, "34 TST 001", "Toyota", "Corolla", 2020, -50);
        assertThrows(IllegalArgumentException.class, negativeMileageVehicle::validate);

        ServiceType invalidService = new ServiceType(null, null, "X", "Açıklama", -100.0, 30, true);
        assertThrows(IllegalArgumentException.class, invalidService::validate);
    }

    @Test
    void testWorkOrderBuilderValidationAndObserverAttachDetach() {
        // Builder eksik zorunlu alan ve negatif tutar doğrulaması
        assertThrows(IllegalArgumentException.class, () -> WorkOrderBuilder.builder()
                .withCustomerId(3L)
                .withServiceTypeId(1L)
                .withBasePrice(500.0)
                .build());

        assertThrows(IllegalArgumentException.class, () -> WorkOrderBuilder.builder()
                .withVehicleId(1L)
                .withCustomerId(3L)
                .withServiceTypeId(1L)
                .withBasePrice(-10.0)
                .build());

        WorkOrder built = WorkOrderBuilder.builder()
                .withVehicleId(1L)
                .withCustomerId(3L)
                .withServiceTypeId(1L)
                .withPricingType("URGENT")
                .withBasePrice(1000.0)
                .withExtraPartsCost(250.0)
                .build();
        assertEquals(1500.0, built.getTotalPrice());

        // Observer dinamik attach / detach kontrolü (gevşek bağlılık testi)
        WorkOrderSubject isolatedSubject = new WorkOrderSubject(List.of());
        int[] triggerCount = {0};
        WorkOrderObserver customObserver = (wo, oldSt, newSt) -> triggerCount[0]++;
        isolatedSubject.attach(customObserver);
        isolatedSubject.notifyObservers(built, "BEKLIYOR", "ISLEME_ALINDI");
        assertEquals(1, triggerCount[0]);

        isolatedSubject.detach(customObserver);
        isolatedSubject.notifyObservers(built, "ISLEME_ALINDI", "BAKIM_DEVAM_EDIYOR");
        assertEquals(1, triggerCount[0], "Detach edilen gözlemci artık tetiklenmemelidir.");
    }

    @Test
    void testCustomerDataIsolationBlocksCrossCustomerAccess() {
        String tempEmail = "izole.musteri." + System.currentTimeMillis() + "@aracservis.com";
        Map<String, Object> otherReg = authService.registerCustomer("Diğer Müşteri", tempEmail, "sifre123", "05009990011", "Kırklareli");
        BaseUser otherCustomer = (BaseUser) otherReg.get("user");
        String otherToken = (String) otherReg.get("token");

        try {
            // Başka müşterinin aracını güncelleme veya silme engellenmeli (403 Forbidden)
            assertThrows(RuntimeException.class, () ->
                    vehicleService.updateVehicle(otherCustomer, 1L, null, "34 HCK 999", "Hack", "Model", 2022, 1000));
            assertThrows(RuntimeException.class, () ->
                    vehicleService.deleteVehicle(otherCustomer, 1L));

            // Başka müşterinin aracının bakım geçmişine API üzerinden erişim 403 dönmeli
            HttpHeaders headers = new HttpHeaders();
            headers.set("X-Auth-Token", otherToken);
            ResponseEntity<Map> resp = restTemplate.exchange(
                    "/api/maintenance-history?vehicleId=1", HttpMethod.GET, new HttpEntity<>(headers), Map.class);
            assertEquals(HttpStatus.FORBIDDEN, resp.getStatusCode());
        } finally {
            userRepository.deleteById(otherCustomer.getId());
        }
    }

    @Test
    void testCrudDeleteAppointmentUpdateAndCustomerFilter() {
        BaseUser customer = (BaseUser) authService.login("musteri@aracservis.com", "musteri123").get("user");
        BaseUser staff = (BaseUser) authService.login("personel@aracservis.com", "personel123").get("user");

        // 1. Araç ekle -> güncelle -> sil (CRUD)
        Vehicle tempVehicle = vehicleService.createVehicle(customer, null, "35 TST 999", "Honda", "Civic", 2022, 15000);
        assertNotNull(tempVehicle.getId());

        // 2. Randevu oluştur -> müşteri adına göre filtrele -> güncelle -> sil
        LocalDate d1 = LocalDate.now().plusDays(50);
        LocalDate d2 = LocalDate.now().plusDays(51);
        Appointment apt = appointmentService.createAppointment(customer, tempVehicle.getId(), 1L, d1, "İlk açıklama");

        var filtered = appointmentService.listAppointments(staff, null, "Ayşe", "35 TST 999", null, null);
        assertEquals(1, filtered.size());

        Appointment updatedApt = appointmentService.updateAppointment(apt.getId(), 2L, d2, "Güncellenmiş açıklama");
        assertEquals(d2, updatedApt.getAppointmentDate());
        assertEquals(2L, updatedApt.getServiceTypeId());
        assertEquals("Güncellenmiş açıklama", updatedApt.getDescription());

        // Aktif randevusu olan araç silinememeli
        assertThrows(RuntimeException.class, () -> vehicleService.deleteVehicle(customer, tempVehicle.getId()));

        // Randevuyu sil -> sonra aracı sil
        appointmentService.deleteAppointment(staff, apt.getId());
        vehicleService.deleteVehicle(customer, tempVehicle.getId());

        // 3. Servis türü oluştur -> sil
        ServiceType tempSt = adminService.createServiceType("Geçici Test Servisi", "Test", 500.0, 30, true);
        assertNotNull(tempSt.getId());
        adminService.deleteServiceType(tempSt.getId());

        // 4. Servis personeli oluştur -> sil
        BaseUser tempStaff = adminService.createStaff("Geçici Personel", "temp.staff@aracservis.com", "test123", "05009998877", "Lastik", "SRV-999");
        assertNotNull(tempStaff.getId());
        adminService.deleteStaff(tempStaff.getId());
    }
}
