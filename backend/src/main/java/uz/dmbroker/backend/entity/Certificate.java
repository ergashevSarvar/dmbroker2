package uz.dmbroker.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;
import org.springframework.format.annotation.DateTimeFormat;

import java.util.Date;

@Entity
@Table(name = "certificates")
@EqualsAndHashCode(callSuper = true)
@AllArgsConstructor
@NoArgsConstructor
@Data
public class Certificate extends AbstractAuditingEntity {
    @Id
    @GeneratedValue(generator = "uuid2")
    @UuidGenerator
    @Column(name = "id", length = 50)
    private String id;

    @Column(name = "user_id", length = 50, nullable = false)
    private String userId;

    @Column(name = "certificate_number", length = 15, nullable = false, unique = true)
    private String certificateNumber;

    @Column(name = "start_date", nullable = false)
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @Temporal(TemporalType.DATE)
    private Date startDate;

    @Column(name = "finish_date", nullable = false)
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @Temporal(TemporalType.DATE)
    private Date finishDate;
    
    // The following fields are inherited from AbstractAuditingEntity:
    // - instime: Instant when the certificate was inserted
    // - updtime: Instant when the certificate was updated
    // - deltime: Instant when the certificate was deleted (if applicable)
    // - insuser: User who inserted the certificate
    // - upduser: User who updated the certificate
    // - deluser: User who deleted the certificate (if applicable)
    // - isdeleted: Flag to indicate if the certificate is deleted (0: not deleted, 1: deleted)
} 