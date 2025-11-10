package uz.dmbroker.backend.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import uz.dmbroker.backend.entity.User;
import uz.dmbroker.backend.service.UserService;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@CrossOrigin
@RequestMapping("/v1/user")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @GetMapping("/check-username/{username}")
    public ResponseEntity<?> checkUsername(@PathVariable String username) {
        Map<String, Object> response = new HashMap<>();
        boolean exists = userService.existsByUsername(username);
        response.put("exists", exists);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/save")
    public ResponseEntity<?> saveUser(@RequestBody User user) {
        Map<String, Object> response = new HashMap<>();

        // Username tekshirish
        if (userService.existsByUsername(user.getUsername())) {
            response.put("success", false);
            response.put("error", "username_exists");
            response.put("message", "Bu foydalanuvchi nomi allaqachon mavjud");
            return ResponseEntity.badRequest().body(response);
        }

        // Email tekshirish
        if (userService.existsByEmail(user.getEmail())) {
            response.put("success", false);
            response.put("error", "email_exists");
            response.put("message", "Bu email allaqachon ro'yxatdan o'tgan");
            return ResponseEntity.badRequest().body(response);
        }

        try {
            User userCreated = userService.save(user);
            response.put("success", true);
            response.put("newUser", userCreated);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "save_error");
            response.put("message", "Ro'yxatdan o'tishda xatolik yuz berdi");
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    /**
     * Foydalanuvchi ma'lumotlarini yangilash
     * @param user Yangilangan foydalanuvchi ma'lumotlari
     * @return Yangilangan foydalanuvchi
     */
    @PostMapping("/update")
    public ResponseEntity<?> updateUser(@RequestBody User user) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Foydalanuvchi mavjudligini tekshirish
            if (!userService.existsByUsername(user.getUsername())) {
                response.put("success", false);
                response.put("error", "user_not_found");
                response.put("message", "Foydalanuvchi topilmadi");
                return ResponseEntity.badRequest().body(response);
            }
            
            // Ma'lumotlarni yangilash
            User existingUser = userService.findByUsername(user.getUsername())
                .orElseThrow(() -> new RuntimeException("Foydalanuvchi topilmadi"));
            
            // Yangilash kerak bo'lgan maydonlarni o'zgartirish
            if (user.getFirstName() != null) existingUser.setFirstName(user.getFirstName());
            if (user.getLastName() != null) existingUser.setLastName(user.getLastName());
            if (user.getFatherName() != null) existingUser.setFatherName(user.getFatherName());
            if (user.getFullName() != null) existingUser.setFullName(user.getFullName());
            if (user.getPassportNo() != null) existingUser.setPassportNo(user.getPassportNo());
            if (user.getPassportDate() != null) existingUser.setPassportDate(user.getPassportDate());
            if (user.getPassportBirthDate() != null) existingUser.setPassportBirthDate(user.getPassportBirthDate());
            if (user.getAddress() != null) existingUser.setAddress(user.getAddress());
            if (user.getPhone() != null) existingUser.setPhone(user.getPhone());
            if (user.getEmail() != null) existingUser.setEmail(user.getEmail());
            if (user.getGender() != null) existingUser.setGender(user.getGender());
            if (user.getStir() != null) existingUser.setStir(user.getStir());
            if (user.getCompanyName() != null) existingUser.setCompanyName(user.getCompanyName());
            if (user.getCompanyType() != null) existingUser.setCompanyType(user.getCompanyType());
            if (user.getEducation() != null) existingUser.setEducation(user.getEducation());
            
            // Foydalanuvchini saqlash
            User updatedUser = userService.save(existingUser);
            
            response.put("success", true);
            response.put("user", updatedUser);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "update_error");
            response.put("message", "Foydalanuvchi ma'lumotlarini yangilashda xatolik yuz berdi: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
    
    /**
     * Barcha foydalanuvchilarni olish
     * @return Barcha foydalanuvchilar ro'yxati
     */
    @GetMapping("/all")
    public ResponseEntity<?> getAllUsers() {
        try {
            List<User> users = userService.findAll();
            return ResponseEntity.ok(users);
        } catch (Exception e) {
            Map<String, Object> response = new HashMap<>();
            response.put("success", false);
            response.put("error", "fetch_error");
            response.put("message", "Foydalanuvchilar ro'yxatini olishda xatolik yuz berdi");
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Foydalanuvchining to'lov holatini yangilash
     * @param username Foydalanuvchi nomi
     * @return Yangilangan foydalanuvchi
     */
    @PostMapping("/update-payment/{username}")
    public ResponseEntity<?> updatePaymentStatus(@PathVariable String username) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Foydalanuvchi mavjudligini tekshirish
            User existingUser = userService.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Foydalanuvchi topilmadi"));
            
            // To'lov holatini yangilash
            existingUser.setIsPiad(1);
            
            // Foydalanuvchini saqlash
            User updatedUser = userService.save(existingUser);
            
            response.put("success", true);
            response.put("user", updatedUser);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "update_error");
            response.put("message", "To'lov holatini yangilashda xatolik yuz berdi: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }

    /**
     * Foydalanuvchining o'qish boshlanish va tugash sanalarini yangilash
     * @param username Foydalanuvchi nomi
     * @param dateRequest O'qish boshlanish va tugash sanalari
     * @return Yangilangan foydalanuvchi
     */
    @PostMapping("/update-dates/{username}")
    public ResponseEntity<?> updateUserDates(@PathVariable String username, @RequestBody Map<String, String> dateRequest) {
        Map<String, Object> response = new HashMap<>();
        
        try {
            // Foydalanuvchi mavjudligini tekshirish
            User existingUser = userService.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Foydalanuvchi topilmadi"));
            
            SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd");
            
            // O'qish boshlanish sanasini yangilash
            String startDateStr = dateRequest.get("startDate");
            if (startDateStr != null && !startDateStr.isEmpty()) {
                Date startDate = dateFormat.parse(startDateStr);
                existingUser.setStartDate(startDate);
            } else {
                existingUser.setStartDate(null);
            }
            
            // O'qish tugash sanasini yangilash
            String finishDateStr = dateRequest.get("finishDate");
            if (finishDateStr != null && !finishDateStr.isEmpty()) {
                Date finishDate = dateFormat.parse(finishDateStr);
                existingUser.setFinishDate(finishDate);
            } else {
                existingUser.setFinishDate(null);
            }
            
            // Sanalarni yangilashda to'lov holati va ta'lim tugallanganligini ham avtomatik 1 ga o'zgartirish
            existingUser.setIsPiad(1);
            existingUser.setEducationFinished(1);
            
            // Foydalanuvchini saqlash
            User updatedUser = userService.save(existingUser);
            
            response.put("success", true);
            response.put("user", updatedUser);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            response.put("success", false);
            response.put("error", "update_error");
            response.put("message", "Sanalarni yangilashda xatolik yuz berdi: " + e.getMessage());
            return ResponseEntity.badRequest().body(response);
        }
    }
}
