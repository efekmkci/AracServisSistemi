package com.aracservis.config;

import com.aracservis.model.Admin;
import com.aracservis.model.Appointment;
import com.aracservis.model.Customer;
import com.aracservis.model.Role;
import com.aracservis.model.ServiceStaff;
import com.aracservis.model.ServiceType;
import com.aracservis.model.Vehicle;
import com.aracservis.model.WorkOrder;
import com.aracservis.pattern.builder.WorkOrderBuilder;
import com.aracservis.pattern.factory.UserFactory;
import com.aracservis.pattern.observer.WorkOrderSubject;
import com.aracservis.pattern.singleton.DatabaseManager;
import com.aracservis.repository.AppointmentRepository;
import com.aracservis.repository.ServiceTypeRepository;
import com.aracservis.repository.UserRepository;
import com.aracservis.repository.VehicleRepository;
import com.aracservis.repository.WorkOrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Uygulama ilk açıldığında servis.db boşsa örnek Yönetici, Servis Personeli, Müşteri,
 * servis türleri, araçlar, randevular ve iş emri verilerini otomatik olarak ekler.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final ServiceTypeRepository serviceTypeRepository;
    private final AppointmentRepository appointmentRepository;
    private final WorkOrderRepository workOrderRepository;
    private final WorkOrderSubject workOrderSubject;

    public DataInitializer(UserRepository userRepository,
                           VehicleRepository vehicleRepository,
                           ServiceTypeRepository serviceTypeRepository,
                           AppointmentRepository appointmentRepository,
                           WorkOrderRepository workOrderRepository,
                           WorkOrderSubject workOrderSubject) {
        this.userRepository = userRepository;
        this.vehicleRepository = vehicleRepository;
        this.serviceTypeRepository = serviceTypeRepository;
        this.appointmentRepository = appointmentRepository;
        this.workOrderRepository = workOrderRepository;
        this.workOrderSubject = workOrderSubject;
    }

    @Override
    public void run(String... args) {
        // Singleton DatabaseManager başlatılır ve tablolar kontrol edilir
        DatabaseManager.getInstance();

        if (userRepository.countAll() > 0) {
            log.info("Mevcut servis.db verisi bulundu, örnek veri ekleme atlandı.");
            return;
        }

        log.info("servis.db boş — başlangıç demo verileri oluşturuluyor...");

        // 1. Örnek Kullanıcılar (Factory Deseni ile)
        Admin admin = (Admin) UserFactory.createUser(
                Role.ADMIN, null, "Ahmet Yılmaz", "admin@aracservis.com",
                PasswordUtil.hash("admin123"), "0532 100 00 01",
                true, LocalDateTime.now(), null, null, null, "Servis Yönetimi"
        );
        userRepository.save(admin);

        ServiceStaff staff = (ServiceStaff) UserFactory.createUser(
                Role.SERVICE_STAFF, null, "Mehmet Demir", "personel@aracservis.com",
                PasswordUtil.hash("personel123"), "0533 200 00 02",
                true, LocalDateTime.now(), null, "Motor & Mekanik Uzmanı", "SRV-101", null
        );
        userRepository.save(staff);

        Customer customer = (Customer) UserFactory.createUser(
                Role.CUSTOMER, null, "Ayşe Kaya", "musteri@aracservis.com",
                PasswordUtil.hash("musteri123"), "0535 300 00 03",
                true, LocalDateTime.now(), "Kadıköy / İstanbul", null, null, null
        );
        userRepository.save(customer);

        // 2. Örnek Servis Türleri
        ServiceType stOil = serviceTypeRepository.save(new ServiceType(
                null, LocalDateTime.now(), "Yağ ve Filtre Değişimi",
                "Tam sentetik motor yağı, yağ filtresi, hava ve polen filtresi değişimi.", 1850.0, 45, true
        ));
        ServiceType stBrake = serviceTypeRepository.save(new ServiceType(
                null, LocalDateTime.now(), "Fren Kontrolü ve Balata Değişimi",
                "Ön/arka fren balatası, disk kontrolü ve fren hidroliği ölçümü.", 2600.0, 60, true
        ));
        ServiceType stPeriodic = serviceTypeRepository.save(new ServiceType(
                null, LocalDateTime.now(), "Periyodik Bakım (15.000 km)",
                "Kapsamlı 32 nokta kontrolü, yağ/filtre seti ve bilgisayarlı arıza taraması.", 4400.0, 120, true
        ));
        ServiceType stTire = serviceTypeRepository.save(new ServiceType(
                null, LocalDateTime.now(), "Lastik Değişimi ve Balans Ayarı",
                "4 mevsim/kışlık lastik değişimi, balans ve rot kontrolü.", 1200.0, 40, true
        ));
        ServiceType stAc = serviceTypeRepository.save(new ServiceType(
                null, LocalDateTime.now(), "Klima Bakımı ve Gaz Dolumu",
                "Klima kompresörü kontrolü, antibakteriyel temizlik ve gaz dolumu.", 1650.0, 50, true
        ));
        serviceTypeRepository.save(new ServiceType(
                null, LocalDateTime.now(), "Motor Arıza Tespiti (OBD-II)",
                "Profesyonel diyagnostik cihaz ile tüm elektronik kontrol ünitelerinin taranması.", 950.0, 30, true
        ));

        // 3. Örnek Araçlar
        Vehicle v1 = vehicleRepository.save(new Vehicle(
                null, LocalDateTime.now(), customer.getId(),
                "34 ABC 123", "Toyota", "Corolla 1.8 Hybrid", 2021, 48500
        ));
        Vehicle v2 = vehicleRepository.save(new Vehicle(
                null, LocalDateTime.now(), customer.getId(),
                "06 XYZ 789", "Volkswagen", "Golf 1.5 TSI", 2019, 82400
        ));

        // 4. Örnek Randevular
        // Geçmişte iş emrine dönüşmüş randevu
        Appointment a1 = appointmentRepository.save(new Appointment(
                null, LocalDateTime.now().minusDays(3), customer.getId(), v1.getId(), stPeriodic.getId(),
                LocalDate.now().minusDays(2), "45.000 km periyodik bakım ve genel kontrol talebi.", "IS_EMRINE_DONUSTU"
        ));

        // Aktif devam eden iş emrine dönüşmüş randevu
        Appointment a2 = appointmentRepository.save(new Appointment(
                null, LocalDateTime.now().minusDays(1), customer.getId(), v2.getId(), stBrake.getId(),
                LocalDate.now(), "Fren pedalında hafif titreme mevcut, disk ve balataların kontrolü.", "IS_EMRINE_DONUSTU"
        ));

        // Onay bekleyen yeni randevu
        appointmentRepository.save(new Appointment(
                null, LocalDateTime.now(), customer.getId(), v1.getId(), stTire.getId(),
                LocalDate.now().plusDays(3), "Kış lastiği geçişi ve balans ayarı.", "BEKLIYOR"
        ));

        // Onaylanmış gelecek randevu (personel iş emrine dönüştürebilsin diye)
        appointmentRepository.save(new Appointment(
                null, LocalDateTime.now(), customer.getId(), v2.getId(), stAc.getId(),
                LocalDate.now().plusDays(5), "Klima soğutma performansı düşük, gaz kontrolü.", "ONAYLANDI"
        ));

        // 5. Örnek İş Emirleri (Builder + Strategy + State + Observer ile)
        WorkOrder completedWo = WorkOrderBuilder.builder()
                .withAppointmentId(a1.getId())
                .withVehicleId(v1.getId())
                .withCustomerId(customer.getId())
                .withStaffId(staff.getId())
                .withServiceTypeId(stPeriodic.getId())
                .withStatus("TESLIM_EDILDI")
                .withPricingType("DISCOUNTED")
                .withBasePrice(stPeriodic.getBasePrice())
                .withExtraPartsCost(350.0)
                .withTechnicianNotes("Yağ, filtreler ve silecek lastikleri yenilendi. Araç sorunsuz teslim edildi.")
                .withCreatedAt(LocalDateTime.now().minusDays(2))
                .withCompletedAt(LocalDateTime.now().minusDays(2).plusHours(3))
                .withDeliveredAt(LocalDateTime.now().minusDays(2).plusHours(4))
                .build();
        completedWo = workOrderRepository.save(completedWo);
        WorkOrder loadedCompleted = workOrderRepository.findById(completedWo.getId()).orElse(completedWo);
        workOrderSubject.notifyObservers(loadedCompleted, "TAMAMLANDI", "TESLIM_EDILDI");

        WorkOrder activeWo = WorkOrderBuilder.builder()
                .withAppointmentId(a2.getId())
                .withVehicleId(v2.getId())
                .withCustomerId(customer.getId())
                .withStaffId(staff.getId())
                .withServiceTypeId(stBrake.getId())
                .withStatus("BAKIM_DEVAM_EDIYOR")
                .withPricingType("STANDARD")
                .withBasePrice(stBrake.getBasePrice())
                .withExtraPartsCost(850.0)
                .withTechnicianNotes("Ön balatalar aşınmış, yeni OEM balata montajı yapılıyor.")
                .withCreatedAt(LocalDateTime.now().minusHours(2))
                .build();
        activeWo = workOrderRepository.save(activeWo);
        WorkOrder loadedActive = workOrderRepository.findById(activeWo.getId()).orElse(activeWo);
        workOrderSubject.notifyObservers(loadedActive, "ISLEME_ALINDI", "BAKIM_DEVAM_EDIYOR");

        // Yağ değişimi referansını da kullanmış olalım (uyarı kalmasın)
        log.info("Demo verileri başarıyla eklendi. İlk servis türü: {}", stOil.getName());
    }
}
