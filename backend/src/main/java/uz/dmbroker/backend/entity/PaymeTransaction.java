package uz.dmbroker.backend.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import org.hibernate.annotations.UuidGenerator;
import java.math.BigDecimal;
import java.util.UUID;
import java.time.Instant;

@Entity
@Table(name = "payme_transactions")
@Getter
@Setter
public class PaymeTransaction extends AbstractAuditingEntity {

    @Id
    @GeneratedValue(generator = "uuid4")
    @UuidGenerator
    @Column(name = "id", length = 50, updatable = false, nullable = false)
    private UUID id;

    @Column(name = "transaction_id", nullable = false, unique = true)
    private String transactionId;

    @Column(name = "payme_method", nullable = false)
    private String paymeMethod;

    @Column(name = "user_id", nullable = false)
    private UUID userId;

    @Column(name = "status_payment", nullable = false)
    private int statusPayment;

    @Column(name = "amount", nullable = false)
    private BigDecimal amount;

    @Column(name = "perform_time")
    private Instant performTime;

    @Column(name = "cancel_time")
    private Instant cancelTime;

    @Column(name = "reason")
    private Integer reason;

    @Column(name = "checker")
    private Integer checker;

    // Getters and Setters
    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public Integer getChecker() {
        return checker;
    }

    public void setChecker(Integer checker) {
        this.checker = checker;
    }

    public String getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(String transactionId) {
        this.transactionId = transactionId;
    }

    public String getPaymeMethod() {
        return paymeMethod;
    }

    public void setPaymeMethod(String paymeMethod) {
        this.paymeMethod = paymeMethod;
    }

    public UUID getUserId() {
        return userId;
    }

    public void setUserId(UUID userId) {
        this.userId = userId;
    }

    public int getStatusPayment() {
        return statusPayment;
    }

    public void setStatusPayment(int statusPayment) {
        this.statusPayment = statusPayment;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public Instant getPerformTime() {
        return performTime;
    }

    public void setPerformTime(Instant performTime) {
        this.performTime = performTime;
    }

    public Instant getCancelTime() {
        return cancelTime;
    }

    public void setCancelTime(Instant cancelTime) {
        this.cancelTime = cancelTime;
    }

    public Integer getReason() {
        return reason;
    }

    public void setReason(Integer reason) {
        this.reason = reason;
    }
} 