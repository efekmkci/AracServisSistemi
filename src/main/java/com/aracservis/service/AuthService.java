package com.aracservis.service;

import com.aracservis.config.ApiException;
import com.aracservis.config.PasswordUtil;
import com.aracservis.model.Admin;
import com.aracservis.model.BaseUser;
import com.aracservis.model.Customer;
import com.aracservis.model.Role;
import com.aracservis.model.ServiceStaff;
import com.aracservis.pattern.factory.UserFactory;
import com.aracservis.repository.SessionRepository;
import com.aracservis.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final SessionRepository sessionRepository;

    public AuthService(UserRepository userRepository, SessionRepository sessionRepository) {
        this.userRepository = userRepository;
        this.sessionRepository = sessionRepository;
    }

    public Map<String, Object> login(String email, String password) {
        if (email == null || email.isBlank() || password == null || password.isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "E-posta ve şifre zorunludur.");
        }
        BaseUser user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "E-posta veya şifre hatalı."));

        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Hesabınız pasif durumdadır. Yönetici ile iletişime geçiniz.");
        }
        if (!PasswordUtil.matches(password, user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "E-posta veya şifre hatalı.");
        }

        String token = UUID.randomUUID().toString();
        sessionRepository.save(token, user.getId(), user.getRole().name());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", token);
        result.put("user", user);
        return result;
    }

    public Map<String, Object> registerCustomer(String fullName, String email, String password, String phone, String address) {
        if (password == null || password.length() < 6) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Şifre en az 6 karakter olmalıdır.");
        }
        if (userRepository.findByEmail(email).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Bu e-posta adresi ile kayıtlı bir kullanıcı zaten var.");
        }

        BaseUser user = UserFactory.createUser(
                Role.CUSTOMER,
                null,
                fullName,
                email,
                PasswordUtil.hash(password),
                phone,
                true,
                LocalDateTime.now(),
                address,
                null,
                null,
                null
        );
        user = userRepository.save(user);

        String token = UUID.randomUUID().toString();
        sessionRepository.save(token, user.getId(), user.getRole().name());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("token", token);
        result.put("user", user);
        return result;
    }

    public void logout(String token) {
        sessionRepository.deleteByToken(token);
    }

    public BaseUser requireUser(String token, Role... allowedRoles) {
        if (token == null || token.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Oturum açmanız gerekiyor.");
        }
        SessionRepository.SessionRecord session = sessionRepository.findByToken(token)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Geçersiz veya süresi dolmuş oturum. Lütfen tekrar giriş yapın."));

        BaseUser user = userRepository.findById(session.userId())
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Kullanıcı hesabı bulunamadı."));

        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Hesabınız pasif durumdadır.");
        }

        if (allowedRoles != null && allowedRoles.length > 0) {
            boolean permitted = Arrays.asList(allowedRoles).contains(user.getRole());
            if (!permitted) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Bu işlem için yetkiniz bulunmamaktadır.");
            }
        }
        return user;
    }

    public BaseUser updateProfile(BaseUser currentUser, String fullName, String phone, String address,
                                  String specialization, String department, String newPassword) {
        if (fullName != null && !fullName.isBlank()) {
            currentUser.setFullName(fullName.trim());
        }
        if (phone != null && !phone.isBlank()) {
            currentUser.setPhone(phone.trim());
        }
        if (currentUser instanceof Customer customer && address != null) {
            customer.setAddress(address.trim());
        }
        if (currentUser instanceof ServiceStaff staff && specialization != null) {
            staff.setSpecialization(specialization.trim());
        }
        if (currentUser instanceof Admin admin && department != null) {
            admin.setDepartment(department.trim());
        }

        userRepository.update(currentUser);

        if (newPassword != null && !newPassword.isBlank()) {
            if (newPassword.length() < 6) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "Yeni şifre en az 6 karakter olmalıdır.");
            }
            userRepository.updatePassword(currentUser.getId(), PasswordUtil.hash(newPassword));
        }
        return userRepository.findById(currentUser.getId()).orElse(currentUser);
    }
}
