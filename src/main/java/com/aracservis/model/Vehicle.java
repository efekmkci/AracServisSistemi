package com.aracservis.model;

import java.time.LocalDateTime;
import java.time.Year;

public class Vehicle extends BaseEntity {

    private Long customerId;
    private String plate;
    private String brand;
    private String model;
    private int year;
    private int mileage;

    // Ek görüntüleme alanları (JOIN ile doldurulur)
    private String customerName;
    private String customerPhone;

    public Vehicle() {
        super();
    }

    public Vehicle(Long id, LocalDateTime createdAt, Long customerId, String plate, String brand, String model, int year, int mileage) {
        super(id, createdAt);
        this.customerId = customerId;
        this.plate = plate;
        this.brand = brand;
        this.model = model;
        this.year = year;
        this.mileage = mileage;
    }

    @Override
    public void validate() {
        if (customerId == null || customerId <= 0) {
            throw new IllegalArgumentException("Araç bir müşteriye bağlı olmalıdır.");
        }
        if (plate == null || plate.trim().length() < 4) {
            throw new IllegalArgumentException("Geçerli bir plaka giriniz (örn: 34 ABC 123).");
        }
        if (brand == null || brand.trim().isEmpty()) {
            throw new IllegalArgumentException("Araç markası boş olamaz.");
        }
        if (model == null || model.trim().isEmpty()) {
            throw new IllegalArgumentException("Araç modeli boş olamaz.");
        }
        int currentYear = Year.now().getValue();
        if (year < 1950 || year > currentYear + 1) {
            throw new IllegalArgumentException("Araç üretim yılı 1950 ile " + (currentYear + 1) + " arasında olmalıdır.");
        }
        if (mileage < 0) {
            throw new IllegalArgumentException("Araç kilometresi negatif olamaz.");
        }
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public String getPlate() {
        return plate;
    }

    public void setPlate(String plate) {
        this.plate = plate != null ? plate.trim().toUpperCase() : null;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public int getYear() {
        return year;
    }

    public void setYear(int year) {
        this.year = year;
    }

    public int getMileage() {
        return mileage;
    }

    public void setMileage(int mileage) {
        this.mileage = mileage;
    }

    public String getCustomerName() {
        return customerName;
    }

    public void setCustomerName(String customerName) {
        this.customerName = customerName;
    }

    public String getCustomerPhone() {
        return customerPhone;
    }

    public void setCustomerPhone(String customerPhone) {
        this.customerPhone = customerPhone;
    }
}
