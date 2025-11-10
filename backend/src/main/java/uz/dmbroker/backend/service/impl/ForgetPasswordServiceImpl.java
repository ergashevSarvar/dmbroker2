package uz.dmbroker.backend.service.impl;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import uz.dmbroker.backend.entity.ForgetPassword;
import uz.dmbroker.backend.entity.User;
import uz.dmbroker.backend.repository.ForgetPasswordRepo;
import uz.dmbroker.backend.repository.UserRepo;
import uz.dmbroker.backend.service.EmailService;
import uz.dmbroker.backend.service.ForgetPasswordService;

import java.util.Optional;
import java.util.Random;

@Service
public class ForgetPasswordServiceImpl implements ForgetPasswordService {

    private final ForgetPasswordRepo forgetPasswordRepo;
    private final UserRepo userRepo;
    private final EmailService emailService;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    public ForgetPasswordServiceImpl(ForgetPasswordRepo forgetPasswordRepo, UserRepo userRepo, 
                                    EmailService emailService, PasswordEncoder passwordEncoder) {
        this.forgetPasswordRepo = forgetPasswordRepo;
        this.userRepo = userRepo;
        this.emailService = emailService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public ForgetPassword createForgetPasswordRequest(String username) {
        // Foydalanuvchini tekshirish
        Optional<User> userOptional = userRepo.findByUsername(username);
        if (userOptional.isEmpty()) {
            throw new RuntimeException("Foydalanuvchi topilmadi: " + username);
        }
        
        User user = userOptional.get();
        
        // Oldingi so'rovlarni o'chirish
        forgetPasswordRepo.findByUsername(username).ifPresent(forgetPasswordRepo::delete);
        
        // 6 xonali tasodifiy kod yaratish
        String confirmText = generateRandomCode();
        
        // Yangi so'rov yaratish
        ForgetPassword forgetPassword = new ForgetPassword();
        forgetPassword.setUsername(username);
        forgetPassword.setUserId(user.getId());
        forgetPassword.setConfirmText(confirmText);
        
        // So'rovni saqlash
        forgetPassword = forgetPasswordRepo.save(forgetPassword);
        
        // Email yuborish
        emailService.sendPasswordResetEmail(username, confirmText);
        
        return forgetPassword;
    }

    @Override
    public boolean verifyForgetPasswordCode(String username, String code) {
        return forgetPasswordRepo.findByUsernameAndConfirmText(username, code).isPresent();
    }

    @Override
    public void resetPassword(String username, String code, String newPassword) {
        // Kodni tekshirish
        Optional<ForgetPassword> forgetPasswordOptional = forgetPasswordRepo.findByUsernameAndConfirmText(username, code);
        if (forgetPasswordOptional.isEmpty()) {
            throw new RuntimeException("Noto'g'ri kod yoki foydalanuvchi nomi");
        }
        
        // Foydalanuvchini topish
        Optional<User> userOptional = userRepo.findByUsername(username);
        if (userOptional.isEmpty()) {
            throw new RuntimeException("Foydalanuvchi topilmadi: " + username);
        }
        
        User user = userOptional.get();
        
        // Parolni yangilash
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepo.save(user);
        
        // So'rovni o'chirish
        forgetPasswordRepo.delete(forgetPasswordOptional.get());
    }
    
    private String generateRandomCode() {
        Random random = new Random();
        int code = 100000 + random.nextInt(900000); // 6 xonali son (100000-999999)
        return String.valueOf(code);
    }
} 