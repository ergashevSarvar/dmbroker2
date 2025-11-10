package uz.dmbroker.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uz.dmbroker.backend.entity.PaymeTransaction;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface PaymeTransactionRepository extends JpaRepository<PaymeTransaction, Long> {
    Optional<PaymeTransaction> findByTransactionId(String transactionId);
    List<PaymeTransaction> findAllByTransactionId(String transactionId);
    List<PaymeTransaction> findByUserIdAndStatusPayment(UUID userId, int statusPayment);
    List<PaymeTransaction> findByStatusPayment(int statusPayment);
} 