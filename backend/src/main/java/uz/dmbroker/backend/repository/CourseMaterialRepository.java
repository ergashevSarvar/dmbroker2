package uz.dmbroker.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uz.dmbroker.backend.entity.CourseMaterial;

import java.util.List;
import java.util.Optional;

@Repository
public interface CourseMaterialRepository extends JpaRepository<CourseMaterial, String> {
    List<CourseMaterial> findByCourseId(Long courseId);
    Optional<CourseMaterial> findByCourseIdAndFileType(Long courseId, String fileType);
    void deleteByCourseId(Long courseId);
    List<CourseMaterial> findAllByCourseIdAndFileType(Long courseId, String fileType);
} 