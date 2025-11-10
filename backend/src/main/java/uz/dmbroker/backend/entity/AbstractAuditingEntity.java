package uz.dmbroker.backend.entity;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.time.LocalDateTime;

@Getter
@Setter
@MappedSuperclass
public abstract class AbstractAuditingEntity {

    @Column(name = "instime")
    private Instant instime;

    @Column(name = "updtime")
    private Instant updtime;

    @Column(name = "deltime")
    private Instant deltime;

    @Column(name = "insuser", length = 50)
    private String insuser;

    @Column(name = "upduser")
    private String upduser;

    @Column(name = "deluser")
    private String deluser;

    @Column(name = "isdeleted")
    private Integer isdeleted;
}
