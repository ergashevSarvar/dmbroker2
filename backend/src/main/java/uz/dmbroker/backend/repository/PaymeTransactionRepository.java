package uz.dmbroker.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uz.dmbroker.backend.entity.PaymeTransaction;

import java.util.Optional;

@Repository
public interface PaymeTransactionRepository extends JpaRepository<PaymeTransaction, Long> {
    Optional<PaymeTransaction> findByTransactionId(String transactionId);
} 