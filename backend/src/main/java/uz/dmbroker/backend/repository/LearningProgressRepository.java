package uz.dmbroker.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uz.dmbroker.backend.entity.LearningProgress;

import java.util.List;
import java.util.Optional;

@Repository
public interface LearningProgressRepository extends JpaRepository<LearningProgress, Long> {
    
    // Foydalanuvchining barcha o'quv jarayonlarini olish
    List<LearningProgress> findByUserId(Long userId);
    
    // Kurs bo'yicha barcha o'quv jarayonlarini olish
    List<LearningProgress> findByCourseId(Long courseId);
    
    // Foydalanuvchi va kurs bo'yicha o'quv jarayonini olish
    Optional<LearningProgress> findByUserIdAndCourseId(Long userId, Long courseId);
    
    // Foydalanuvchi, kurs va fayl turi bo'yicha o'quv jarayonini olish
    Optional<LearningProgress> findByUserIdAndCourseIdAndFileType(Long userId, Long courseId, String fileType);
    
    // Yakunlangan kurslar ro'yxatini olish
    List<LearningProgress> findByUserIdAndIsFinished(Long userId, Integer isFinished);
    
    // Foydalanuvchi va kurs bo'yicha o'quv jarayoni mavjudligini tekshirish
    boolean existsByUserIdAndCourseId(Long userId, Long courseId);
    
    // Foydalanuvchi, kurs va fayl turi bo'yicha o'quv jarayoni mavjudligini tekshirish
    boolean existsByUserIdAndCourseIdAndFileType(Long userId, Long courseId, String fileType);
} 