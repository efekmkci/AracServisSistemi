package com.aracservis.service;

import com.aracservis.config.ApiException;
import com.aracservis.model.Appointment;
import com.aracservis.model.BaseUser;
import com.aracservis.model.Role;
import com.aracservis.model.ServiceType;
import com.aracservis.model.Vehicle;
import com.aracservis.repository.AppointmentRepository;
import com.aracservis.repository.ServiceTypeRepository;
import com.aracservis.repository.VehicleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final VehicleRepository vehicleRepository;
    private final ServiceTypeRepository serviceTypeRepository;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              VehicleRepository vehicleRepository,
                              ServiceTypeRepository serviceTypeRepository) {
        this.appointmentRepository = appointmentRepository;
        this.vehicleRepository = vehicleRepository;
        this.serviceTypeRepository = serviceTypeRepository;
    }

    public Appointment createAppointment(BaseUser requester, Long vehicleId, Long serviceTypeId,
                                         LocalDate appointmentDate, String description) {
        Vehicle vehicle = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Seçilen araç bulunamadı."));

        if (requester.getRole() == Role.CUSTOMER && !vehicle.getCustomerId().equals(requester.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Yalnızca kendi araçlarınız için randevu oluşturabilirsiniz.");
        }

        ServiceType serviceType = serviceTypeRepository.findById(serviceTypeId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Seçilen servis türü bulunamadı."));
        if (!serviceType.isActive()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Seçilen servis türü şu anda aktif değil.");
        }

        if (appointmentDate == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Randevu tarihi belirtilmelidir.");
        }
        if (appointmentDate.isBefore(LocalDate.now())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Geçmiş bir tarihe randevu oluşturulamaz.");
        }

        // İş Kuralı: Aynı araç için aynı tarihte çakışan randevu engellenir
        if (appointmentRepository.existsActiveByVehicleAndDate(vehicleId, appointmentDate)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    vehicle.getPlate() + " plakalı araç için " + appointmentDate + " tarihinde zaten aktif bir randevu bulunmaktadır.");
        }

        Appointment appointment = new Appointment(
                null,
                LocalDateTime.now(),
                vehicle.getCustomerId(),
                vehicleId,
                serviceTypeId,
                appointmentDate,
                description != null ? description.trim() : "",
                "BEKLIYOR"
        );
        Appointment saved = appointmentRepository.save(appointment);
        return appointmentRepository.findById(saved.getId()).orElse(saved);
    }

    public List<Appointment> listAppointments(BaseUser requester, String date, String customer, String plate, Long serviceTypeId, String status) {
        if (requester.getRole() == Role.CUSTOMER) {
            return appointmentRepository.findByCustomerId(requester.getId());
        }
        return appointmentRepository.findFiltered(date, customer, plate, serviceTypeId, status);
    }

    public Appointment updateAppointment(Long appointmentId, Long serviceTypeId, LocalDate appointmentDate, String description) {
        Appointment existing = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Randevu bulunamadı."));

        if ("IS_EMRINE_DONUSTU".equals(existing.getStatus()) || "IPTAL_EDILDI".equals(existing.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "İş emrine dönüşmüş veya iptal edilmiş randevu güncellenemez.");
        }

        if (serviceTypeId != null) {
            ServiceType st = serviceTypeRepository.findById(serviceTypeId)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Seçilen servis türü bulunamadı."));
            if (!st.isActive()) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Seçilen servis türü aktif değil.");
            }
            existing.setServiceTypeId(serviceTypeId);
        }

        if (appointmentDate != null) {
            if (appointmentDate.isBefore(LocalDate.now())) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Randevu tarihi geçmiş bir tarih olamaz.");
            }
            if (appointmentRepository.existsActiveByVehicleAndDateExcludingId(existing.getVehicleId(), appointmentDate, appointmentId)) {
                throw new ApiException(HttpStatus.CONFLICT,
                        existing.getVehiclePlate() + " plakalı araç için " + appointmentDate + " tarihinde zaten başka bir aktif randevu bulunmaktadır.");
            }
            existing.setAppointmentDate(appointmentDate);
        }

        if (description != null) {
            existing.setDescription(description.trim());
        }

        appointmentRepository.update(existing);
        return appointmentRepository.findById(appointmentId).orElse(existing);
    }

    public void deleteAppointment(BaseUser requester, Long appointmentId) {
        Appointment existing = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Randevu bulunamadı."));

        if (requester.getRole() == Role.CUSTOMER && !existing.getCustomerId().equals(requester.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Yalnızca kendi randevularınızı silebilirsiniz.");
        }
        if ("IS_EMRINE_DONUSTU".equals(existing.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "İş emrine dönüştürülmüş randevu silinemez.");
        }
        if ("ONAYLANDI".equals(existing.getStatus()) && requester.getRole() == Role.CUSTOMER) {
            throw new ApiException(HttpStatus.CONFLICT, "Onaylanmış randevuyu silmeden önce iptal etmelisiniz.");
        }

        appointmentRepository.deleteById(appointmentId);
    }

    public Appointment approveAppointment(Long appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Randevu bulunamadı."));
        if (!"BEKLIYOR".equals(appointment.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "Yalnızca 'Bekliyor' durumundaki randevular onaylanabilir.");
        }
        appointmentRepository.updateStatus(appointmentId, "ONAYLANDI");
        return appointmentRepository.findById(appointmentId).orElse(appointment);
    }

    public Appointment cancelAppointment(BaseUser requester, Long appointmentId) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Randevu bulunamadı."));

        if (requester.getRole() == Role.CUSTOMER && !appointment.getCustomerId().equals(requester.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Yalnızca kendi randevularınızı iptal edebilirsiniz.");
        }
        if ("IS_EMRINE_DONUSTU".equals(appointment.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "İş emrine dönüştürülmüş randevu iptal edilemez.");
        }
        if ("IPTAL_EDILDI".equals(appointment.getStatus())) {
            throw new ApiException(HttpStatus.CONFLICT, "Randevu zaten iptal edilmiş.");
        }

        appointmentRepository.updateStatus(appointmentId, "IPTAL_EDILDI");
        return appointmentRepository.findById(appointmentId).orElse(appointment);
    }
}
