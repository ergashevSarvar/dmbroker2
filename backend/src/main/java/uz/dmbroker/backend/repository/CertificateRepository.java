package uz.dmbroker.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uz.dmbroker.backend.entity.Certificate;

import java.util.Date;
import java.util.List;
import java.util.Optional;

@Repository
public interface CertificateRepository extends JpaRepository<Certificate, String> {
    
    /**
     * Find certificates by user ID
     * @param userId the user ID
     * @return list of certificates
     */
    List<Certificate> findByUserId(String userId);
    
    /**
     * Find certificates by user ID and isdeleted flag
     * @param userId the user ID
     * @param isdeleted the isdeleted flag (0: not deleted, 1: deleted)
     * @return list of certificates
     */
    List<Certificate> findByUserIdAndIsdeleted(String userId, Integer isdeleted);
    
    /**
     * Check if a certificate with the given certificate number exists
     * @param certificateNumber the certificate number
     * @return true if the certificate number exists, false otherwise
     */
    boolean existsByCertificateNumber(String certificateNumber);
    
    Optional<Certificate> findByCertificateNumber(String certificateNumber);
    
    List<Certificate> findByStartDateBefore(Date date);
    
    List<Certificate> findByFinishDateAfter(Date date);
    
    List<Certificate> findByUserIdAndStartDateBeforeAndFinishDateAfter(String userId, Date startDate, Date endDate);
    
    Optional<Certificate> findByCertificateNumberAndIsdeleted(String certificateNumber, Integer isdeleted);
} 