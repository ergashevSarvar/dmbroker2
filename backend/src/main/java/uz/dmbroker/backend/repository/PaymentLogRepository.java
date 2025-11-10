package uz.dmbroker.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uz.dmbroker.backend.entity.PaymentLog;
import java.util.UUID;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentLogRepository extends JpaRepository<PaymentLog, UUID> {
    
    Optional<PaymentLog> findByTransactionId(String transactionId);
    
    List<PaymentLog> findByUserId(String userId);
    
    Optional<PaymentLog> findByTransactionIdAndPaymeMethod(String transactionId, String paymeMethod);
    
    List<PaymentLog> findByUserIdAndStatusPayment(String userId, int statusPayment);
} 