package uz.dmbroker.backend.entity;


import jakarta.persistence.Column;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.Instant;

@MappedSuperclass
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
public class AbstractAuditingEntity {
    @CreatedBy
    @Column(name = "INSUSER", length = 50, updatable = false)
    private String insUser;

    @CreatedDate
    @Column(name = "INSTIME", updatable = false)
    private Instant createdDate;

    @LastModifiedBy
    @Column(name = "UPDUSER")
    private String updUser;

    @LastModifiedDate
    @Column(name = "UPDTIME")
    private Instant updTime;

    @Column(name = "DELUSER")
    private String delUser;

    @Column(name = "DELTIME")
    private Instant delTime;

    @Column(name = "ISDELETED")
    private int isDeleted = 0;
}
