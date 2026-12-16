# PRJ-6: Araç Servis ve Bakım Yönetim Sistemi (OtoServis Pro)

## 1. Projenin Adı, Amacı ve Kapsamı

**Proje Adı:** PRJ-6 — Araç Servis ve Bakım Yönetim Sistemi (*OtoServis Pro*)

**Amaç:**  
Oto servis işletmelerinde müşteri, araç, randevu, iş emri, fiyatlandırma, bildirim ve araç bakım geçmişi süreçlerini tek bir web tabanlı platformda dijitalleştirerek hatasız, izlenebilir ve rol bazlı yönetilebilir hâle getirmektir.

**Kapsam:**
- **Müşteri Yönetimi & Self-Servis:** Müşteriler kayıt olup giriş yapabilir, profillerini güncelleyebilir, araçlarını kaydedebilir, çakışma kontrollü servis randevusu alabilir, aktif iş emirlerinin aşamalarını canlı izleyebilir, bildirimlerini ve araç bakım geçmişini yalnızca kendi verileri kapsamında görüntüleyebilir.
- **Servis Operasyonu (Personel):** Servis personeli müşteri/araç arayabilir (ad, telefon, plaka), yeni müşteri/araç ekleyebilir, randevuları filtreleyip onaylayabilir veya iptal edebilir, randevudan veya doğrudan iş emri açabilir, iş emri aşamalarını **State** deseniyle güvenli biçimde ilerletebilir ve **Strategy** deseniyle ücret hesaplayıp kaydedebilir.
- **Yönetim & Raporlama (Yönetici):** Yönetici servis personellerini ve servis türleri/fiyat listesini tanımlayıp güncelleyebilir, tüm randevu, iş emri, ciro ve sistem istatistiklerini özet panel üzerinden takip edebilir.
- **İş Kuralları:** Aynı araç için aynı tarihte çakışan aktif randevu oluşturulması engellenir; tüm API uç noktalarında oturum tokenı (`X-Auth-Token`) ve rol bazlı yetkilendirme zorunludur.

---

## 2. Kullanılan Teknolojiler ve Uygulama Mimarisi

| Katman | Teknoloji / Kütüphane | Açıklama |
| :--- | :--- | :--- |
| **Programlama Dili** | Java 17 | `pom.xml` üzerinde `<java.version>17</java.version>` (`--release 17`) |
| **Backend Framework** | Spring Boot 3.4.5 (`spring-boot-starter-web`) | Gömülü Tomcat, REST API, statik kaynak sunumu |
| **Veritabanı** | SQLite (`org.xerial:sqlite-jdbc` 3.46.1.3) | Proje kökünde otomatik oluşan `servis.db` dosyası |
| **Veri Erişimi** | Saf JDBC (`java.sql.*`) | Hibernate/JPA kullanılmadan doğrudan SQL + Singleton bağlantı yönetimi |
| **Ön Yüz (Frontend)** | HTML5, CSS3, Vanilla JavaScript | `src/main/resources/static/` altında Türkçe, modern, responsive SPA |
| **Derleme & Test** | Maven Wrapper (`mvnw.cmd`), JUnit 5, Spring Boot Test | Bağımsız kurulum ve otomatik entegrasyon testleri |

### Katmanlı Paket Yapısı

```text
src/main/java/com/aracservis/
├── AracServisApplication.java         # Spring Boot giriş noktası
├── config/                            # DataInitializer, PasswordUtil, ApiException, GlobalExceptionHandler
├── controller/                        # REST API uç noktaları (Auth, Vehicle, Appointment, WorkOrder, CustomerPortal, AdminStaff)
├── service/                           # İş kuralları ve yetkilendirme (AuthService, VehicleService, AppointmentService, WorkOrderService, AdminService)
├── repository/                        # Saf JDBC SQLite depoları (User, Vehicle, ServiceType, Appointment, WorkOrder, Notification, MaintenanceHistory, Session)
├── model/                             # 2 Abstract Class (BaseUser, BaseEntity) ve tüm domain modelleri
└── pattern/                           # 6 Zorunlu Tasarım Deseni
    ├── singleton/                     # DatabaseManager
    ├── factory/                       # UserFactory
    ├── state/                         # WorkOrderState + 6 somut durum sınıfı + WorkOrderStateFactory
    ├── observer/                      # WorkOrderSubject, WorkOrderObserver, CustomerNotificationObserver, MaintenanceHistoryObserver
    ├── strategy/                      # PricingStrategy, StandardPricing, UrgentPricing, DiscountedPricing, PricingContext
    └── builder/                       # WorkOrderBuilder
```

**Mimari Akış:**  
`Web UI (index.html / app.js)` → `Controller (REST API + X-Auth-Token)` → `Service (İş Kuralları + Tasarım Desenleri)` → `Repository (Saf JDBC)` → `DatabaseManager (Singleton)` → `SQLite (servis.db)`

---

## 3. Kullanıcı Rolleri ve Rol Bazlı Yetkiler

Sistemde `com.aracservis.model.Role` enum'ı ile tanımlanan 3 rol vardır ve her istek `AuthService.requireUser(token, Role...)` üzerinden doğrulanır (yetkisiz erişimlerde `401 Unauthorized` / `403 Forbidden` döner):

| Rol | Sınıf | Temel Yetkiler ve Erişim Sınırları |
| :--- | :--- | :--- |
| **Müşteri (`CUSTOMER`)** | `Customer` | Kayıt olma, giriş yapma, profil güncelleme; kendi araçlarını ekleme/listeleme/güncelleme/silme; kendi araçları için randevu oluşturma/listeleme/iptal etme/silme; yalnızca kendi iş emirlerini, bildirimlerini ve araç bakım geçmişini görüntüleme. |
| **Servis Personeli (`SERVICE_STAFF`)** | `ServiceStaff` | Müşteri ve araç listeleme, ad/telefon/plaka ile arama, yeni müşteri/araç ekleme, güncelleme ve silme; randevuları tarih/müşteri/plaka/servis türü/duruma göre filtreleme, onaylama, güncelleme, iptal etme ve silme; randevudan veya doğrudan iş emri oluşturma; iş emri durumunu State deseniyle ilerletme; Strategy deseniyle fiyat hesaplayıp kaydetme (bakım geçmişiyle senkronize); bakım geçmişini izleme. |
| **Yönetici (`ADMIN`)** | `Admin` | Servis personeli ekleme/listeleme/güncelleme/silme (aktif/pasif yapma, şifre sıfırlama); servis türleri, temel fiyat ve tahmini süre tanımlama/güncelleme/silme; özet panelde (Dashboard) tüm KPI metriklerini, ciroyu, randevuları ve iş emirlerini görüntüleme; ayrıca tüm personel operasyonlarını yönetme yetkisi. |

---

## 4. Kullanılan Abstract Class'lar ve Tasarım Desenleri

### 4.1. İki Soyut Sınıf (Abstract Class)

#### 1. `BaseUser` (`src/main/java/com/aracservis/model/BaseUser.java`)
- **Amacı:** Sistemdeki tüm kullanıcı türlerinin ortak özelliklerini (`id`, `fullName`, `email`, `passwordHash`, `phone`, `role`, `active`, `createdAt`) ve temel doğrulama mantığını (`validate()`) tek çatı altında toplar; her alt sınıfı `getRoleDisplayName()` ve `getPermissions()` soyut metotlarını uygulamaya zorlar.
- **Türeyen Sınıflar:** `Customer` (`address`), `ServiceStaff` (`specialization`, `employeeCode`), `Admin` (`department`).
- **Kullanılmasaydı çıkacak tasarım sorunu:** Her kullanıcı rolü için ortak kimlik ve doğrulama alanları tekrar edilirdi (kod tekrarı), `AuthService` ve `UserRepository` tüm rolleri ortak bir üst tip üzerinden polimorfik olarak işleyemez ve her servis katmanında rol bazlı ayrı metotlar/tablolar yazmak gerekirdi.

#### 2. `BaseEntity` (`src/main/java/com/aracservis/model/BaseEntity.java`)
- **Amacı:** Veritabanında saklanan temel iş varlıklarının ortak alanlarını (`id`, `createdAt`) tanımlar ve `public abstract void validate();` sözleşmesi ile her varlığın kaydedilmeden önce kendi veri tutarlılığını kontrol etmesini zorunlu kılar.
- **Türeyen Sınıflar:** `Vehicle`, `Appointment`, `WorkOrder`, `ServiceType`.
- **Kullanılmasaydı çıkacak tasarım sorunu:** Doğrulama kuralları farklı controller ve repository sınıflarına dağınık biçimde serpilir, yeni eklenen bir varlıkta `id`/`createdAt` yönetimi tutarsızlaşır ve eksik/geçersiz verilerin doğrudan SQLite'a yazılması riski artardı.

---

### 4.2. Altı Tasarım Deseni (6 Design Patterns)

#### Desen 1 — Singleton (`DatabaseManager`)
- **Amaç:** SQLite veritabanı (`jdbc:sqlite:servis.db`) bağlantısının uygulama genelinde tek bir örnek (`getInstance()`) üzerinden güvenli ve senkronize biçimde yönetilmesini, `PRAGMA foreign_keys = ON` ayarının uygulanmasını ve tüm tabloların açılışta otomatik oluşturulmasını sağlar.
- **Uygulandığı Dosyalar:** `pattern/singleton/DatabaseManager.java` ve bunu kullanan tüm `repository/*Repository.java` sınıfları ile `config/DataInitializer.java`.
- **İlişkiler:** Tüm JDBC repository sınıfları `DatabaseManager.getInstance()` çağrısı ile ortak `dbLock` senkronizasyonu altında sorgu çalıştırır.
- **Kullanılmasaydı çıkacak tasarım sorunu:** Dosya tabanlı SQLite veritabanına her istekte bağımsız bağlantılar açılır, eşzamanlı yazma isteklerinde `SQLITE_BUSY / database is locked` hataları oluşur, bağlantı sızıntıları yaşanır ve şema oluşturma mantığı birden çok yere dağılırdı.

#### Desen 2 — Factory (`UserFactory`)
- **Amaç:** Kullanıcı rolüne (`Role` veya `String`) göre doğru `BaseUser` alt sınıfını (`Customer`, `ServiceStaff`, `Admin`) tek merkezden üretir.
- **Uygulandığı Dosyalar:** `pattern/factory/UserFactory.java`; çağrıldığı yerler: `repository/UserRepository.java` (`mapRow`), `service/AuthService.java`, `service/AdminService.java`, `config/DataInitializer.java`.
- **İlişkiler:** `BaseUser` hiyerarşisi ile sıkı iş birliği içindedir; veritabanından okunan her satır veya yeni oluşturulan her kullanıcı bu fabrika üzerinden somut rol nesnesine dönüştürülür.
- **Kullanılmasaydı çıkacak tasarım sorunu:** `new Customer(...)`, `new ServiceStaff(...)`, `new Admin(...)` oluşturma blokları ve `switch/if-else` dallanmaları tüm servis ve repository sınıflarına yayılır; yeni bir rol eklendiğinde projenin onlarca yerinde değişiklik yapılması gerekirdi (Open/Closed prensibinin ihlali).

#### Desen 3 — State (`WorkOrderState` ve Somut Durum Sınıfları)
- **Amaç:** İş emrinin yaşam döngüsündeki her durumu ayrı bir nesne olarak modeller ve yalnızca geçerli durum geçişlerine izin verir:
  `Bekliyor (BEKLIYOR)` → `İşleme Alındı (ISLEME_ALINDI)` → `Bakım/Onarım Devam Ediyor (BAKIM_DEVAM_EDIYOR)` → `Tamamlandı (TAMAMLANDI)` → `Teslim Edildi (TESLIM_EDILDI)` (ayrıca `Bekliyor`, `İşleme Alındı`, `Bakım/Onarım Devam Ediyor` aşamalarından `İptal Edildi (IPTAL_EDILDI)` durumuna geçiş mümkündür).
- **Uygulandığı Dosyalar:** `pattern/state/WorkOrderState.java`, `PendingState.java`, `InProcessState.java`, `MaintenanceInProgressState.java`, `CompletedState.java`, `DeliveredState.java`, `CancelledState.java`, `WorkOrderStateFactory.java`, `model/WorkOrder.java` (`transitionTo`), `service/WorkOrderService.java`.
- **İlişkiler:** `WorkOrder` nesnesi aktif `WorkOrderState` durumunu tutar ve `transitionTo(targetStatus)` çağrısını mevcut durum nesnesine devreder. Geçersiz bir atlama (ör. `Bekliyor` → `Teslim Edildi`) `IllegalStateException` ile engellenir.
- **Kullanılmasaydı çıkacak tasarım sorunu:** İş emri durum geçişleri tek bir serviste karmaşık ve bakımı zor iç içe `if-else` bloklarına dönüşür, geçersiz durum atlamalarını gözden kaçırma olasılığı artar ve yeni bir servis aşaması (ör. `Parça Bekliyor`) eklemek mevcut kodu kırardı.

#### Desen 4 — Observer (`WorkOrderSubject` ve Gözlemciler)
- **Amaç:** Bir iş emri oluşturulduğunda veya durumu değiştiğinde (ör. `Tamamlandı` / `Teslim Edildi`) ilgili yan etkilerin gevşek bağlı (loosely coupled) biçimde otomatik tetiklenmesini sağlar.
- **Uygulandığı Dosyalar:** `pattern/observer/WorkOrderObserver.java`, `WorkOrderSubject.java`, `CustomerNotificationObserver.java`, `MaintenanceHistoryObserver.java`, `service/WorkOrderService.java`, `config/DataInitializer.java`.
- **İlişkiler:** `WorkOrderService` durum değişikliğini kaydettikten sonra yalnızca `workOrderSubject.notifyObservers(updated, oldStatus, newStatus)` çağrısını yapar. `CustomerNotificationObserver` müşteriye `notifications` tablosuna kayıt düşerken, `MaintenanceHistoryObserver` aracın `maintenance_history` tablosunu otomatik olarak ekler/günceller.
- **Kullanılmasaydı çıkacak tasarım sorunu:** `WorkOrderService` hem bildirim deposuna hem bakım geçmişi deposuna (ve ileride e-posta/SMS servislerine) doğrudan bağımlı olur, tek sorumluluk ilkesi (SRP) bozulur ve yeni bir olay dinleyicisi eklemek için temel iş emri kodunun değiştirilmesi gerekirdi.

#### Desen 5 — Strategy (`PricingStrategy` ve Fiyatlandırma Stratejileri)
- **Amaç:** Servis ücretinin çalışma zamanında seçilen fiyatlandırma politikasına göre dinamik hesaplanmasını sağlar:
  - `StandardPricing` (`STANDARD`): $\text{Temel Ücret} + \text{Ek Parça}$
  - `UrgentPricing` (`URGENT`): $(\text{Temel Ücret} \times 1.25) + \text{Ek Parça}$ (+%25 acil servis katsayısı)
  - `DiscountedPricing` (`DISCOUNTED`): $(\text{Temel Ücret} \times 0.85) + \text{Ek Parça}$ (%15 sadakat/kampanya indirimi)
- **Uygulandığı Dosyalar:** `pattern/strategy/PricingStrategy.java`, `StandardPricing.java`, `UrgentPricing.java`, `DiscountedPricing.java`, `PricingContext.java`; kullanıldığı yerler: `pattern/builder/WorkOrderBuilder.java`, `service/WorkOrderService.java`.
- **İlişkiler:** `PricingContext`, seçilen stratejiyi çözer ve `executeCalculation(basePrice, extraPartsCost)` üzerinden toplam tutarı hesaplar; `WorkOrderBuilder` da iş emri oluşturulurken doğrudan bu stratejiyi kullanır.
- **Kullanılmasaydı çıkacak tasarım sorunu:** Ücret hesaplama formülleri servis katmanında `switch/if` bloklarıyla sabit kodlanır, yeni bir tarife (ör. Filo Anlaşması, Garanti Kapsamı) eklendiğinde mevcut hesaplama kodları riskli biçimde değiştirilmek zorunda kalırdı.

#### Desen 6 — Builder (`WorkOrderBuilder`)
- **Amaç:** Çok sayıda zorunlu ve opsiyonel alana sahip (`appointmentId`, `vehicleId`, `customerId`, `staffId`, `serviceTypeId`, `status`, `pricingType`, `basePrice`, `extraPartsCost`, `totalPrice`, `technicianNotes`, `completedAt`, `deliveredAt`) `WorkOrder` nesnesini okunabilir, adım adım (fluent API) ve doğrulanmış biçimde inşa eder.
- **Uygulandığı Dosyalar:** `pattern/builder/WorkOrderBuilder.java`; kullanıldığı yerler: `service/WorkOrderService.java`, `repository/WorkOrderRepository.java`, `config/DataInitializer.java`.
- **İlişkiler:** `build()` aşamasında `WorkOrderStateFactory` ile başlangıç durumunu bağlar, `PricingContext` (Strategy) ile toplam ücreti hesaplar ve `WorkOrder.validate()` (BaseEntity) çağrısı yaparak geçersiz nesne üretimini engeller.
- **Kullanılmasaydı çıkacak tasarım sorunu:** 12+ parametreli karmaşık yapıcı metotlar (telescoping constructor anti-pattern) veya eksik alanlarla tutarsız durumda bırakılmış `WorkOrder` nesneleri ortaya çıkardı.

---

## 5. UML Diyagramları

### 5.1. Use-Case Diyagramı

```mermaid
flowchart LR
    M["Müşteri (Customer)"]
    P["Servis Personeli (ServiceStaff)"]
    Y["Yönetici (Admin)"]

    subgraph Sistem["PRJ-6: Araç Servis ve Bakım Yönetim Sistemi"]
        subgraph MusteriIslemleri["Müşteri Kullanım Senaryoları"]
            UC1(["Kayıt Ol / Giriş Yap / Profil Güncelle"])
            UC2(["Kendi Araçlarını Ekle / Listele / Güncelle / Sil"])
            UC3(["Randevu Oluştur (Çakışma Kontrollü) / İptal Et / Sil"])
            UC4(["Kendi İş Emirlerini ve Aşamalarını Takip Et"])
            UC5(["Bildirimleri ve Bakım Geçmişini Görüntüle"])
        end

        subgraph PersonelIslemleri["Servis Personeli Kullanım Senaryoları"]
            UC6(["Müşteri ve Araç Ara (Ad / Telefon / Plaka)"])
            UC7(["Yeni Müşteri ve Araç Ekle / Güncelle / Sil"])
            UC8(["Randevuları Filtrele (Tarih/Müşteri/Plaka/Tür) / Onayla / Güncelle / İptal / Sil"])
            UC9(["Randevudan veya Doğrudan İş Emri Oluştur (Builder)"])
            UC10(["İş Emri Durumunu İlerlet (State + Observer)"])
            UC11(["Servis Ücretini Hesapla ve Kaydet (Strategy)"])
        end

        subgraph YoneticiIslemleri["Yönetici Kullanım Senaryoları"]
            UC12(["Servis Personeli Ekle / Listele / Güncelle / Sil"])
            UC13(["Servis Türleri ve Temel Fiyatları Ekle / Güncelle / Sil"])
            UC14(["Özet Panelde Ciro, Randevu ve İş Emirlerini İzle"])
        end
    end

    M --> UC1
    M --> UC2
    M --> UC3
    M --> UC4
    M --> UC5

    P --> UC1
    P --> UC6
    P --> UC7
    P --> UC8
    P --> UC9
    P --> UC10
    P --> UC11

    Y --> UC1
    Y --> UC12
    Y --> UC13
    Y --> UC14
    Y --> UC6
    Y --> UC8
    Y --> UC10
```

---

### 5.2. ER Diyagramı (SQLite `servis.db` Şeması)

```mermaid
erDiagram
    USERS {
        INTEGER id PK
        TEXT full_name
        TEXT email UK
        TEXT password_hash
        TEXT phone
        TEXT role
        TEXT address
        TEXT specialization
        TEXT employee_code
        TEXT department
        INTEGER active
        TEXT created_at
    }

    VEHICLES {
        INTEGER id PK
        INTEGER customer_id FK
        TEXT plate UK
        TEXT brand
        TEXT model
        INTEGER year
        INTEGER mileage
        TEXT created_at
    }

    SERVICE_TYPES {
        INTEGER id PK
        TEXT name UK
        TEXT description
        REAL base_price
        INTEGER estimated_duration_minutes
        INTEGER active
        TEXT created_at
    }

    APPOINTMENTS {
        INTEGER id PK
        INTEGER customer_id FK
        INTEGER vehicle_id FK
        INTEGER service_type_id FK
        TEXT appointment_date
        TEXT description
        TEXT status
        TEXT created_at
    }

    WORK_ORDERS {
        INTEGER id PK
        INTEGER appointment_id FK
        INTEGER vehicle_id FK
        INTEGER customer_id FK
        INTEGER staff_id FK
        INTEGER service_type_id FK
        TEXT status
        TEXT pricing_type
        REAL base_price
        REAL extra_parts_cost
        REAL total_price
        TEXT technician_notes
        TEXT completed_at
        TEXT delivered_at
        TEXT created_at
    }

    NOTIFICATIONS {
        INTEGER id PK
        INTEGER user_id FK
        INTEGER work_order_id FK
        TEXT title
        TEXT message
        INTEGER is_read
        TEXT created_at
    }

    MAINTENANCE_HISTORY {
        INTEGER id PK
        INTEGER vehicle_id FK
        INTEGER work_order_id UK
        TEXT service_type_name
        TEXT performed_by_name
        INTEGER mileage_at_service
        TEXT notes
        REAL total_cost
        TEXT status
        TEXT service_date
        TEXT created_at
    }

    SESSIONS {
        TEXT token PK
        INTEGER user_id FK
        TEXT role
        TEXT created_at
    }

    USERS ||--o{ VEHICLES : "sahip olur (customer_id)"
    USERS ||--o{ APPOINTMENTS : "oluşturur (customer_id)"
    VEHICLES ||--o{ APPOINTMENTS : "için alınır (vehicle_id)"
    SERVICE_TYPES ||--o{ APPOINTMENTS : "seçilir (service_type_id)"
    APPOINTMENTS ||--o| WORK_ORDERS : "dönüşür (appointment_id)"
    VEHICLES ||--o{ WORK_ORDERS : "işlem görür (vehicle_id)"
    USERS ||--o{ WORK_ORDERS : "müşterisi (customer_id)"
    USERS ||--o{ WORK_ORDERS : "sorumlu personel (staff_id)"
    SERVICE_TYPES ||--o{ WORK_ORDERS : "uygulanır (service_type_id)"
    USERS ||--o{ NOTIFICATIONS : "alır (user_id)"
    WORK_ORDERS ||--o{ NOTIFICATIONS : "tetikler (work_order_id)"
    VEHICLES ||--o{ MAINTENANCE_HISTORY : "geçmişini tutar (vehicle_id)"
    WORK_ORDERS ||--o| MAINTENANCE_HISTORY : "kaydeder (work_order_id)"
    USERS ||--o{ SESSIONS : "oturum açar (user_id)"
```

---

### 5.3. Class Diyagramı (2 Abstract Class + 6 Tasarım Deseni)

```mermaid
classDiagram
    class BaseUser {
        <<abstract>>
        #Long id
        #String fullName
        #String email
        #String passwordHash
        #String phone
        #Role role
        #boolean active
        #LocalDateTime createdAt
        +getRoleDisplayName()* String
        +getPermissions()* List~String~
        +validate() void
    }

    class Customer {
        -String address
        +getRoleDisplayName() String
        +getPermissions() List~String~
    }

    class ServiceStaff {
        -String specialization
        -String employeeCode
        +getRoleDisplayName() String
        +getPermissions() List~String~
    }

    class Admin {
        -String department
        +getRoleDisplayName() String
        +getPermissions() List~String~
    }

    class UserFactory {
        <<Factory>>
        +createUser(Role, ...) BaseUser$
        +createNewUser(Role, ...) BaseUser$
    }

    BaseUser <|-- Customer
    BaseUser <|-- ServiceStaff
    BaseUser <|-- Admin
    UserFactory ..> BaseUser : creates

    class BaseEntity {
        <<abstract>>
        #Long id
        #LocalDateTime createdAt
        +validate()* void
    }

    class Vehicle {
        -Long customerId
        -String plate
        -String brand
        -String model
        -int year
        -int mileage
        +validate() void
    }

    class Appointment {
        -Long customerId
        -Long vehicleId
        -Long serviceTypeId
        -LocalDate appointmentDate
        -String status
        +validate() void
    }

    class ServiceType {
        -String name
        -double basePrice
        -int estimatedDurationMinutes
        -boolean active
        +validate() void
    }

    class WorkOrder {
        -Long appointmentId
        -Long vehicleId
        -Long customerId
        -Long staffId
        -Long serviceTypeId
        -String status
        -String pricingType
        -double basePrice
        -double extraPartsCost
        -double totalPrice
        -WorkOrderState state
        +transitionTo(String) void
        +validate() void
    }

    BaseEntity <|-- Vehicle
    BaseEntity <|-- Appointment
    BaseEntity <|-- ServiceType
    BaseEntity <|-- WorkOrder

    class DatabaseManager {
        <<Singleton>>
        -DatabaseManager instance$
        -Connection connection
        -DatabaseManager(String)
        +getInstance()$ DatabaseManager
        +execute(SqlTask) T
        +executeVoid(SqlVoidTask) void
    }

    class WorkOrderBuilder {
        <<Builder>>
        +builder()$ WorkOrderBuilder
        +withVehicleId(Long) WorkOrderBuilder
        +withPricingType(String) WorkOrderBuilder
        +withBasePrice(double) WorkOrderBuilder
        +withExtraPartsCost(double) WorkOrderBuilder
        +build() WorkOrder
    }

    WorkOrderBuilder ..> WorkOrder : builds

    class WorkOrderState {
        <<interface>>
        +getStatusCode() String
        +getDisplayName() String
        +getAllowedNextStatuses() List~String~
        +transitionTo(WorkOrder, String) WorkOrderState
    }

    class PendingState
    class InProcessState
    class MaintenanceInProgressState
    class CompletedState
    class DeliveredState
    class CancelledState

    WorkOrderState <|.. PendingState
    WorkOrderState <|.. InProcessState
    WorkOrderState <|.. MaintenanceInProgressState
    WorkOrderState <|.. CompletedState
    WorkOrderState <|.. DeliveredState
    WorkOrderState <|.. CancelledState
    WorkOrder o-- WorkOrderState : currentState

    class PricingStrategy {
        <<interface>>
        +getCode() String
        +calculatePrice(double, double) double
    }

    class StandardPricing
    class UrgentPricing
    class DiscountedPricing
    class PricingContext {
        -PricingStrategy strategy
        +executeCalculation(double, double) double
    }

    PricingStrategy <|.. StandardPricing
    PricingStrategy <|.. UrgentPricing
    PricingStrategy <|.. DiscountedPricing
    PricingContext o-- PricingStrategy
    WorkOrderBuilder ..> PricingContext : uses

    class WorkOrderSubject {
        -List~WorkOrderObserver~ observers
        +attach(WorkOrderObserver) void
        +detach(WorkOrderObserver) void
        +notifyObservers(WorkOrder, String, String) void
    }

    class WorkOrderObserver {
        <<interface>>
        +onWorkOrderStatusChanged(WorkOrder, String, String) void
    }

    class CustomerNotificationObserver
    class MaintenanceHistoryObserver

    WorkOrderSubject o-- WorkOrderObserver
    WorkOrderObserver <|.. CustomerNotificationObserver
    WorkOrderObserver <|.. MaintenanceHistoryObserver
    CustomerNotificationObserver ..> DatabaseManager : writes notifications
    MaintenanceHistoryObserver ..> DatabaseManager : updates history
```

---

### 5.4. Sequence Diyagramı (Randevudan İş Emri Oluşturma → Durum Geçişi → Observer Akışı)

```mermaid
sequenceDiagram
    actor Staff as Servis Personeli
    participant UI as Web Arayüzü (app.js)
    participant Ctrl as WorkOrderController
    participant Auth as AuthService
    participant Svc as WorkOrderService
    participant Bld as WorkOrderBuilder & PricingContext
    participant WO as WorkOrder & WorkOrderState
    participant Repo as WorkOrderRepository (DatabaseManager)
    participant Subj as WorkOrderSubject
    participant NotifObs as CustomerNotificationObserver
    participant HistObs as MaintenanceHistoryObserver

    Note over Staff,HistObs: 1. Adım — Randevudan İş Emri Oluşturma (Builder + Strategy + Observer)
    Staff->>UI: "İş Emri Aç" (Strateji + Ek Parça + Not)
    UI->>Ctrl: POST /api/work-orders/from-appointment/{appointmentId}
    Ctrl->>Auth: requireUser(token, SERVICE_STAFF, ADMIN)
    Auth-->>Ctrl: BaseUser (ServiceStaff)
    Ctrl->>Svc: createFromAppointment(appointmentId, staff, pricingType, extraParts, notes)
    Svc->>Bld: WorkOrderBuilder.builder()...withPricingType().build()
    Bld-->>Svc: Doğrulanmış WorkOrder (status = BEKLIYOR, totalPrice hesaplı)
    Svc->>Repo: save(workOrder) & appointment.status = IS_EMRINE_DONUSTU
    Repo-->>Svc: Kayıtlı WorkOrder (#id)
    Svc->>Subj: notifyObservers(workOrder, null, "BEKLIYOR")
    Subj->>NotifObs: onWorkOrderStatusChanged() -> notifications INSERT
    Subj->>HistObs: onWorkOrderStatusChanged() -> maintenance_history UPSERT
    Svc-->>Ctrl: WorkOrder
    Ctrl-->>UI: 200 OK (JSON)

    Note over Staff,HistObs: 2. Adım — Durumun "Tamamlandı" Yapılması (State + Observer)
    Staff->>UI: İş emrini "Tamamlandı" durumuna ilerlet
    UI->>Ctrl: PUT /api/work-orders/{id}/status (targetStatus: "TAMAMLANDI")
    Ctrl->>Auth: requireUser(token, SERVICE_STAFF, ADMIN)
    Auth-->>Ctrl: BaseUser (ServiceStaff)
    Ctrl->>Svc: transitionStatus(id, "TAMAMLANDI", staff, notes)
    Svc->>Repo: findById(id)
    Repo-->>Svc: WorkOrder (mevcut durum: BAKIM_DEVAM_EDIYOR)
    Svc->>WO: workOrder.transitionTo("TAMAMLANDI")
    WO->>WO: MaintenanceInProgressState geçiş doğrulaması -> CompletedState
    WO-->>Svc: Güncel durum = TAMAMLANDI, completedAt = now()
    Svc->>Repo: update(workOrder) -> SQLite work_orders UPDATE
    Repo-->>Svc: Güncellenmiş WorkOrder
    Svc->>Subj: notifyObservers(updated, "BAKIM_DEVAM_EDIYOR", "TAMAMLANDI")
    Subj->>NotifObs: Müşteriye "Aracınızın Bakımı Tamamlandı!" bildirimi ekle
    Subj->>HistObs: maintenance_history tablosunu güncel tutar/durum ile UPSERT et
    Svc-->>Ctrl: Güncel WorkOrder
    Ctrl-->>UI: 200 OK (Bildirim ve bakım geçmişi güncellendi)
```

---

## 6. Kurulum, Yapılandırma ve Çalıştırma Adımları

### Ön Gereksinimler
- **Java 17** veya üzeri JDK (projede `mvnw.cmd` yüklü olduğundan ayrıca Maven kurmanıza gerek yoktur; ilk çalıştırmada Apache Maven 3.9.9 otomatik indirilir).
- **Port:** Uygulama varsayılan olarak `8080` portunda çalışır (`src/main/resources/application.properties` dosyasından değiştirilebilir).
- **Veritabanı:** İlk açılışta proje kök klasöründe `servis.db` dosyası, tüm tablolar ve demo verileri (`DataInitializer`) otomatik olarak oluşturulur.

### Derleme, Test ve Çalıştırma Komutları (Windows PowerShell)

1. **Projeyi derleme:**
   ```powershell
   .\mvnw.cmd clean compile
   ```

2. **Otomatik entegrasyon testlerini çalıştırma** (Singleton, Factory, State, Observer, Strategy, Builder, rol yetkilendirme ve çakışan randevu kontrolleri):
   ```powershell
   .\mvnw.cmd test
   ```

3. **Uygulamayı başlatma:**
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

4. **Tarayıcıdan erişim:**  
   Uygulama ayağa kalktıktan sonra [http://localhost:8080](http://localhost:8080) adresini açın.

### Hazır Demo Hesap Bilgileri

Giriş ekranındaki **Test / Demo Hesap Bilgileri** kutusundan tek tıkla doldurarak tüm rolleri hemen test edebilirsiniz:

| Rol | Ad Soyad | E-posta | Şifre |
| :--- | :--- | :--- | :--- |
| **Yönetici** | Ahmet Yılmaz | `admin@aracservis.com` | `admin123` |
| **Servis Personeli** | Mehmet Demir | `personel@aracservis.com` | `personel123` |
| **Müşteri** | Ayşe Kaya | `musteri@aracservis.com` | `musteri123` |

---

## 7. Ekip Üyeleri ve GitHub Profil Bağlantıları

| # | Ad Soyad | Öğrenci Numarası | Görev / Sorumluluk Alanı | GitHub Profili |
| :-: | :--- | :--- | :--- | :--- |
| 1 | *[Efe EKMEKCİ]* | *[1240505075]* | *[ Frontend (HTML/CSS/JS) & Testler]* | [@kullaniciadi1](https://github.com/kullaniciadi1) |
| 2 | *[Üye 2 Ad Soyad]* | *[Öğrenci No]* | *[Örn: Veritabanı (SQLite/JDBC) & REST API]* | [@kullaniciadi2](https://github.com/kullaniciadi2) |

