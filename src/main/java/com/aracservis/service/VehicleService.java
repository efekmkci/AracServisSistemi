package com.aracservis.service;

import com.aracservis.config.ApiException;
import com.aracservis.model.BaseUser;
import com.aracservis.model.Role;
import com.aracservis.model.Vehicle;
import com.aracservis.repository.UserRepository;
import com.aracservis.repository.VehicleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final UserRepository userRepository;

    public VehicleService(VehicleRepository vehicleRepository, UserRepository userRepository) {
        this.vehicleRepository = vehicleRepository;
        this.userRepository = userRepository;
    }

    public List<Vehicle> listVehicles(BaseUser requester, String query) {
        if (requester.getRole() == Role.CUSTOMER) {
            return vehicleRepository.findByCustomerId(requester.getId());
        }
        return vehicleRepository.searchAll(query);
    }

    public List<Vehicle> listByCustomer(Long customerId) {
        return vehicleRepository.findByCustomerId(customerId);
    }

    public Vehicle createVehicle(BaseUser requester, Long customerId, String plate, String brand, String model, int year, int mileage) {
        Long ownerId = requester.getRole() == Role.CUSTOMER ? requester.getId() : customerId;
        if (ownerId == null) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Araç sahibi müşteri seçilmelidir.");
        }
        BaseUser owner = userRepository.findById(ownerId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Müşteri bulunamadı."));
        if (owner.getRole() != Role.CUSTOMER) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Araç yalnızca müşteri hesaplarına tanımlanabilir.");
        }
        if (plate != null && vehicleRepository.findByPlate(plate).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu plaka (" + plate.trim().toUpperCase() + ") sistemde zaten kayıtlı.");
        }

        Vehicle vehicle = new Vehicle(null, LocalDateTime.now(), ownerId, plate, brand, model, year, mileage);
        vehicle.setPlate(plate);
        Vehicle saved = vehicleRepository.save(vehicle);
        return vehicleRepository.findById(saved.getId()).orElse(saved);
    }

    public Vehicle updateVehicle(BaseUser requester, Long vehicleId, Long customerId, String plate, String brand, String model, int year, int mileage) {
        Vehicle existing = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Araç bulunamadı."));

        if (requester.getRole() == Role.CUSTOMER && !existing.getCustomerId().equals(requester.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Yalnızca kendi araçlarınızı güncelleyebilirsiniz.");
        }

        if (plate != null && !plate.trim().equalsIgnoreCase(existing.getPlate())) {
            Optional<Vehicle> duplicate = vehicleRepository.findByPlate(plate);
            if (duplicate.isPresent() && !duplicate.get().getId().equals(vehicleId)) {
                throw new ApiException(HttpStatus.CONFLICT, "Bu plaka başka bir araçta kayıtlı.");
            }
            existing.setPlate(plate);
        }

        if (requester.getRole() != Role.CUSTOMER && customerId != null) {
            existing.setCustomerId(customerId);
        }
        if (brand != null) existing.setBrand(brand);
        if (model != null) existing.setModel(model);
        if (year > 0) existing.setYear(year);
        if (mileage >= 0) existing.setMileage(mileage);

        vehicleRepository.update(existing);
        return vehicleRepository.findById(vehicleId).orElse(existing);
    }

    public void deleteVehicle(BaseUser requester, Long vehicleId) {
        Vehicle existing = vehicleRepository.findById(vehicleId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Silinecek araç bulunamadı."));

        if (requester.getRole() == Role.CUSTOMER && !existing.getCustomerId().equals(requester.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Yalnızca kendi araçlarınızı silebilirsiniz.");
        }
        if (vehicleRepository.hasActiveAppointmentsOrWorkOrders(vehicleId)) {
            throw new ApiException(HttpStatus.CONFLICT,
                    "Bu aracın aktif randevusu veya devam eden iş emri olduğu için silinemez.");
        }
        vehicleRepository.deleteById(vehicleId);
    }
}
