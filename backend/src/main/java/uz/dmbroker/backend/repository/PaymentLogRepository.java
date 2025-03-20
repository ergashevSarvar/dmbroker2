package uz.dmbroker.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uz.dmbroker.backend.entity.PaymentLog;

import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentLogRepository extends JpaRepository<PaymentLog, Long> {
    
    Optional<PaymentLog> findByTransactionId(String transactionId);
    
    List<PaymentLog> findByUserId(String userId);
    
    Optional<PaymentLog> findByTransactionIdAndPaymentMethod(String transactionId, String paymentMethod);
    
    List<PaymentLog> findByUserIdAndPaymentStatus(String userId, String paymentStatus);
} 