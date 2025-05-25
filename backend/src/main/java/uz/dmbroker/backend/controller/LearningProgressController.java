package uz.dmbroker.backend.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import uz.dmbroker.backend.entity.LearningProgress;
import uz.dmbroker.backend.entity.User;
import uz.dmbroker.backend.repository.UserRepository;
import uz.dmbroker.backend.service.LearningProgressService;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/learning-progress")
@RequiredArgsConstructor
public class LearningProgressController {

    private final LearningProgressService learningProgressService;
    private final UserRepository userRepository;

    /**
     * Foydalanuvchining joriy kurs bo'yicha o'quv jarayonini saqlash
     * @param courseId Kurs ID
     * @param fileType Fayl turi (pdf yoki pptx)
     * @param timer O'qish vaqti (sekundlarda) - ixtiyoriy
     * @param isFinished Yakunlangan yoki yo'qligi (1=yakunlangan, 0=davom etmoqda)
     * @return Saqlangan o'quv jarayoni
     */
    @PostMapping("/save")
    public ResponseEntity<?> saveProgress(
            @RequestParam("courseId") Long courseId,
            @RequestParam("fileType") String fileType,
            @RequestParam(value = "timer", required = false, defaultValue = "120") Integer timer,
            @RequestParam(value = "isFinished", defaultValue = "0") Integer isFinished) {
        
        try {
            // Joriy foydalanuvchini olish
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String currentUsername = authentication.getName();
            
            Optional<User> userOptional = userRepository.findByUsername(currentUsername);
            if (userOptional.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Foydalanuvchi topilmadi"
                ));
            }
            
            User user = userOptional.get();
            // UUID ni hash qilish orqali Long ga o'tkazish
            Long userId = (long) user.getId().hashCode();
            if (userId < 0) userId = -userId; // Musbat qiymat qilish
            LearningProgress progress = learningProgressService.saveProgress(userId, courseId, fileType, timer, isFinished);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "O'quv jarayoni saqlandi",
                "data", progress
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Xatolik yuz berdi: " + e.getMessage()
            ));
        }
    }

    /**
     * Foydalanuvchining barcha o'quv jarayonlarini olish
     * @return O'quv jarayonlari ro'yxati
     */
    @GetMapping("/my-progress")
    public ResponseEntity<?> getMyProgress() {
        try {
            // Joriy foydalanuvchini olish
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String currentUsername = authentication.getName();
            
            Optional<User> userOptional = userRepository.findByUsername(currentUsername);
            if (userOptional.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Foydalanuvchi topilmadi"
                ));
            }
            
            User user = userOptional.get();
            // UUID ni hash qilish orqali Long ga o'tkazish
            Long userId = (long) user.getId().hashCode();
            if (userId < 0) userId = -userId; // Musbat qiymat qilish
            List<LearningProgress> progressList = learningProgressService.getUserProgress(userId);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "data", progressList
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Xatolik yuz berdi: " + e.getMessage()
            ));
        }
    }

    /**
     * Foydalanuvchining kurs bo'yicha o'quv jarayonini olish
     * @param courseId Kurs ID
     * @param fileType Fayl turi (pdf yoki pptx)
     * @return O'quv jarayoni
     */
    @GetMapping("/course/{courseId}/{fileType}")
    public ResponseEntity<?> getCourseProgressByFileType(
            @PathVariable Long courseId,
            @PathVariable String fileType) {
        try {
            // Joriy foydalanuvchini olish
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String currentUsername = authentication.getName();
            
            Optional<User> userOptional = userRepository.findByUsername(currentUsername);
            if (userOptional.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Foydalanuvchi topilmadi"
                ));
            }
            
            User user = userOptional.get();
            // UUID ni hash qilish orqali Long ga o'tkazish
            Long userId = (long) user.getId().hashCode();
            if (userId < 0) userId = -userId; // Musbat qiymat qilish
            Optional<LearningProgress> progressOptional = learningProgressService.getUserCourseProgress(userId, courseId, fileType);
            
            if (progressOptional.isEmpty()) {
                return ResponseEntity.ok(Map.of(
                    "success", true,
                    "exists", false,
                    "message", "O'quv jarayoni topilmadi"
                ));
            }
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "exists", true,
                "data", progressOptional.get()
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Xatolik yuz berdi: " + e.getMessage()
            ));
        }
    }

    /**
     * Kursni yakunlangan deb belgilash
     * @param courseId Kurs ID
     * @param fileType Fayl turi (pdf yoki pptx)
     * @return Yangilangan o'quv jarayoni
     */
    @PostMapping("/complete/{courseId}/{fileType}")
    public ResponseEntity<?> markCourseAsCompleted(
            @PathVariable Long courseId,
            @PathVariable String fileType) {
        try {
            // Joriy foydalanuvchini olish
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String currentUsername = authentication.getName();
            
            Optional<User> userOptional = userRepository.findByUsername(currentUsername);
            if (userOptional.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Foydalanuvchi topilmadi"
                ));
            }
            
            User user = userOptional.get();
            // UUID ni hash qilish orqali Long ga o'tkazish
            Long userId = (long) user.getId().hashCode();
            if (userId < 0) userId = -userId; // Musbat qiymat qilish
            LearningProgress progress = learningProgressService.markAsCompleted(userId, courseId, fileType);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Kurs yakunlandi",
                "data", progress
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Xatolik yuz berdi: " + e.getMessage()
            ));
        }
    }

    /**
     * Yakunlangan kurslar ro'yxatini olish
     * @return Yakunlangan kurslar ro'yxati
     */
    @GetMapping("/completed")
    public ResponseEntity<?> getCompletedCourses() {
        try {
            // Joriy foydalanuvchini olish
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String currentUsername = authentication.getName();
            
            Optional<User> userOptional = userRepository.findByUsername(currentUsername);
            if (userOptional.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Foydalanuvchi topilmadi"
                ));
            }
            
            User user = userOptional.get();
            // UUID ni hash qilish orqali Long ga o'tkazish
            Long userId = (long) user.getId().hashCode();
            if (userId < 0) userId = -userId; // Musbat qiymat qilish
            List<LearningProgress> completedCourses = learningProgressService.getCompletedCourses(userId);
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "data", completedCourses
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Xatolik yuz berdi: " + e.getMessage()
            ));
        }
    }
} 