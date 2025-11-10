package uz.dmbroker.backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import uz.dmbroker.backend.entity.LearningProgress;
import uz.dmbroker.backend.repository.LearningProgressRepository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class LearningProgressService {

    private final LearningProgressRepository learningProgressRepository;

    /**
     * Foydalanuvchining kurs bo'yicha o'quv jarayonini saqlash yoki yangilash
     * @param userId Foydalanuvchi ID
     * @param courseId Kurs ID
     * @param fileType Fayl turi (pdf yoki pptx)
     * @param timer O'qish vaqti (sekundlarda)
     * @param isFinished Yakunlangan yoki yo'qligi (1=yakunlangan, 0=davom etmoqda)
     * @return Saqlangan o'quv jarayoni
     */
    public LearningProgress saveProgress(Long userId, Long courseId, String fileType, Integer timer, Integer isFinished) {
        Optional<LearningProgress> existingProgress = learningProgressRepository.findByUserIdAndCourseIdAndFileType(userId, courseId, fileType);
        
        LearningProgress progress;
        if (existingProgress.isPresent()) {
            // Mavjud bo'lsa yangilash
            progress = existingProgress.get();
            progress.setTimer(timer);
            progress.setIsFinished(isFinished);
            progress.setUpdtime(Instant.now());
        } else {
            // Yangi yaratish
            progress = new LearningProgress();
            progress.setUserId(userId);
            progress.setCourseId(courseId);
            progress.setFileType(fileType);
            progress.setTimer(timer);
            progress.setIsFinished(isFinished);
            progress.setInstime(Instant.now());
            progress.setIsdeleted(0);
        }
        
        return learningProgressRepository.save(progress);
    }

    /**
     * Foydalanuvchining barcha o'quv jarayonlarini olish
     * @param userId Foydalanuvchi ID
     * @return O'quv jarayonlari ro'yxati
     */
    public List<LearningProgress> getUserProgress(Long userId) {
        return learningProgressRepository.findByUserId(userId);
    }

    /**
     * Foydalanuvchining yakunlangan kurslarini olish
     * @param userId Foydalanuvchi ID
     * @return Yakunlangan kurslar ro'yxati
     */
    public List<LearningProgress> getCompletedCourses(Long userId) {
        return learningProgressRepository.findByUserIdAndIsFinished(userId, 1);
    }

    /**
     * Foydalanuvchining kurs bo'yicha o'quv jarayonini olish
     * @param userId Foydalanuvchi ID
     * @param courseId Kurs ID
     * @param fileType Fayl turi (pdf yoki pptx)
     * @return O'quv jarayoni (mavjud bo'lsa)
     */
    public Optional<LearningProgress> getUserCourseProgress(Long userId, Long courseId, String fileType) {
        return learningProgressRepository.findByUserIdAndCourseIdAndFileType(userId, courseId, fileType);
    }

    /**
     * O'quv jarayonini yakunlangan deb belgilash
     * @param userId Foydalanuvchi ID
     * @param courseId Kurs ID
     * @param fileType Fayl turi (pdf yoki pptx)
     * @return Yangilangan o'quv jarayoni
     */
    public LearningProgress markAsCompleted(Long userId, Long courseId, String fileType) {
        Optional<LearningProgress> progressOptional = learningProgressRepository.findByUserIdAndCourseIdAndFileType(userId, courseId, fileType);
        
        LearningProgress progress;
        if (progressOptional.isPresent()) {
            progress = progressOptional.get();
        } else {
            progress = new LearningProgress();
            progress.setUserId(userId);
            progress.setCourseId(courseId);
            progress.setFileType(fileType);
            progress.setTimer(0);
            progress.setInstime(Instant.now());
            progress.setIsdeleted(0);
        }
        
        progress.setIsFinished(1);
        progress.setUpdtime(Instant.now());
        
        return learningProgressRepository.save(progress);
    }

    /**
     * O'quv jarayonini o'chirish
     * @param id O'quv jarayoni ID
     */
    public void deleteProgress(Long id) {
        learningProgressRepository.deleteById(id);
    }
} 