package uz.dmbroker.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import uz.dmbroker.backend.entity.Course;

import java.util.List;

@Repository
public interface CourseRepository extends JpaRepository<Course, Long> {
    List<Course> findByBobId(String bobId);
    
    @Query("SELECT DISTINCT c.bobId FROM Course c ORDER BY c.bobId")
    List<String> findDistinctBobIds();
} 