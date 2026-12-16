package com.aracservis.service;

import com.aracservis.config.ApiException;
import com.aracservis.config.PasswordUtil;
import com.aracservis.model.BaseUser;
import com.aracservis.model.Customer;
import com.aracservis.model.Role;
import com.aracservis.model.ServiceStaff;
import com.aracservis.model.ServiceType;
import com.aracservis.pattern.factory.UserFactory;
import com.aracservis.repository.AppointmentRepository;
import com.aracservis.repository.ServiceTypeRepository;
import com.aracservis.repository.UserRepository;
import com.aracservis.repository.VehicleRepository;
import com.aracservis.repository.WorkOrderRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class AdminService {

    private final UserRepository userRepository;
    private final VehicleRepository vehicleRepository;
    private final ServiceTypeRepository serviceTypeRepository;
    private final AppointmentRepository appointmentRepository;
    private final WorkOrderRepository workOrderRepository;

    public AdminService(UserRepository userRepository,
                        VehicleRepository vehicleRepository,
                        ServiceTypeRepository serviceTypeRepository,
                        AppointmentRepository appointmentRepository,
                        WorkOrderRepository workOrderRepository) {
        this.userRepository = userRepository;
        this.vehicleRepository = vehicleRepository;
        this.serviceTypeRepository = serviceTypeRepository;
        this.appointmentRepository = appointmentRepository;
        this.workOrderRepository = workOrderRepository;
    }

    // --- Müşteri Yönetimi (Personel & Yönetici) ---
    public List<BaseUser> searchCustomers(String query) {
        return userRepository.searchCustomers(query);
    }

    public BaseUser createCustomerByStaff(String fullName, String email, String password, String phone, String address) {
        if (userRepository.findByEmail(email).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu e-posta adresi zaten kayıtlı.");
        }
        String rawPass = (password != null && !password.isBlank()) ? password : "musteri123";
        if (rawPass.length() < 6) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Şifre en az 6 karakter olmalıdır.");
        }
        BaseUser customer = UserFactory.createUser(
                Role.CUSTOMER, null, fullName, email, PasswordUtil.hash(rawPass),
                phone, true, LocalDateTime.now(), address, null, null, null
        );
        return userRepository.save(customer);
    }

    public BaseUser updateCustomer(Long id, String fullName, String email, String phone, String address, Boolean active) {
        BaseUser existing = userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Müşteri bulunamadı."));
        if (existing.getRole() != Role.CUSTOMER) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Belirtilen kullanıcı müşteri değil.");
        }
        if (fullName != null && !fullName.isBlank()) existing.setFullName(fullName.trim());
        if (email != null && !email.isBlank()) existing.setEmail(email.trim().toLowerCase());
        if (phone != null && !phone.isBlank()) existing.setPhone(phone.trim());
        if (existing instanceof Customer c && address != null) c.setAddress(address.trim());
        if (active != null) existing.setActive(active);
        return userRepository.update(existing);
    }

    // --- Servis Personeli Yönetimi (Yönetici) ---
    public List<BaseUser> listStaff() {
        return userRepository.findByRole(Role.SERVICE_STAFF);
    }

    public BaseUser createStaff(String fullName, String email, String password, String phone,
                                String specialization, String employeeCode) {
        if (userRepository.findByEmail(email).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu e-posta adresi zaten kullanılıyor.");
        }
        if (password == null || password.length() < 6) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Personel şifresi en az 6 karakter olmalıdır.");
        }
        String code = (employeeCode != null && !employeeCode.isBlank())
                ? employeeCode.trim().toUpperCase()
                : "SRV-" + (100 + userRepository.countByRole(Role.SERVICE_STAFF) + 1);

        BaseUser staff = UserFactory.createUser(
                Role.SERVICE_STAFF, null, fullName, email, PasswordUtil.hash(password),
                phone, true, LocalDateTime.now(), null, specialization, code, null
        );
        return userRepository.save(staff);
    }

    public BaseUser updateStaff(Long id, String fullName, String email, String phone,
                                String specialization, String employeeCode, Boolean active, String newPassword) {
        BaseUser existing = userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Servis personeli bulunamadı."));
        if (existing.getRole() != Role.SERVICE_STAFF) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Belirtilen kullanıcı servis personeli değil.");
        }
        if (fullName != null && !fullName.isBlank()) existing.setFullName(fullName.trim());
        if (email != null && !email.isBlank()) existing.setEmail(email.trim().toLowerCase());
        if (phone != null && !phone.isBlank()) existing.setPhone(phone.trim());
        if (existing instanceof ServiceStaff s) {
            if (specialization != null) s.setSpecialization(specialization.trim());
            if (employeeCode != null && !employeeCode.isBlank()) s.setEmployeeCode(employeeCode.trim().toUpperCase());
        }
        if (active != null) existing.setActive(active);
        userRepository.update(existing);

        if (newPassword != null && !newPassword.isBlank()) {
            if (newPassword.length() < 6) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Şifre en az 6 karakter olmalıdır.");
            }
            userRepository.updatePassword(id, PasswordUtil.hash(newPassword));
        }
        return userRepository.findById(id).orElse(existing);
    }

    public void deleteStaff(Long id) {
        BaseUser existing = userRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Servis personeli bulunamadı."));
        if (existing.getRole() != Role.SERVICE_STAFF) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Belirtilen kullanıcı servis personeli değil.");
        }
        if (userRepository.hasAssignedWorkOrders(id)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Bu personele atanmış iş emirleri bulunduğu için silinemez; bunun yerine hesabı pasif yapabilirsiniz.");
        }
        userRepository.deleteById(id);
    }

    // --- Servis Türleri Yönetimi (Yönetici) ---
    public List<ServiceType> listServiceTypes(boolean onlyActive) {
        return serviceTypeRepository.findAll(onlyActive);
    }

    public ServiceType createServiceType(String name, String description, double basePrice, int estimatedDurationMinutes, boolean active) {
        ServiceType st = new ServiceType(null, LocalDateTime.now(), name, description, basePrice, estimatedDurationMinutes, active);
        return serviceTypeRepository.save(st);
    }

    public ServiceType updateServiceType(Long id, String name, String description, double basePrice, int estimatedDurationMinutes, boolean active) {
        ServiceType existing = serviceTypeRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Servis türü bulunamadı."));
        existing.setName(name);
        existing.setDescription(description);
        existing.setBasePrice(basePrice);
        existing.setEstimatedDurationMinutes(estimatedDurationMinutes);
        existing.setActive(active);
        return serviceTypeRepository.update(existing);
    }

    public void deleteServiceType(Long id) {
        serviceTypeRepository.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Servis türü bulunamadı."));
        if (serviceTypeRepository.isReferenced(id)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Bu servis türü mevcut randevu veya iş emirlerinde kullanıldığı için silinemez; bunun yerine pasif yapabilirsiniz.");
        }
        serviceTypeRepository.deleteById(id);
    }

    // --- Yönetici Özet Paneli ---
    public Map<String, Object> getDashboardSummary() {
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalCustomers", userRepository.countByRole(Role.CUSTOMER));
        stats.put("totalStaff", userRepository.countByRole(Role.SERVICE_STAFF));
        stats.put("totalVehicles", vehicleRepository.countAll());
        stats.put("totalServiceTypes", serviceTypeRepository.countAll());
        stats.put("totalAppointments", appointmentRepository.countAll());
        stats.put("pendingAppointments", appointmentRepository.countByStatus("BEKLIYOR"));
        stats.put("confirmedAppointments", appointmentRepository.countByStatus("ONAYLANDI"));
        stats.put("totalWorkOrders", workOrderRepository.countAll());
        stats.put("activeWorkOrders",
                workOrderRepository.countByStatus("BEKLIYOR")
                        + workOrderRepository.countByStatus("ISLEME_ALINDI")
                        + workOrderRepository.countByStatus("BAKIM_DEVAM_EDIYOR"));
        stats.put("completedWorkOrders",
                workOrderRepository.countByStatus("TAMAMLANDI")
                        + workOrderRepository.countByStatus("TESLIM_EDILDI"));
        stats.put("totalRevenue", Math.round(workOrderRepository.sumTotalRevenue() * 100.0) / 100.0);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("stats", stats);
        result.put("appointments", appointmentRepository.findFiltered(null, null, null, null, null));
        result.put("workOrders", workOrderRepository.findAll(null, null));
        return result;
    }
}
