package uz.dmbroker.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.security.core.GrantedAuthority;

@Entity
@Data
@AllArgsConstructor
@NoArgsConstructor
public class Role implements GrantedAuthority {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "ID", nullable = false)
    private Integer id;

    @Column(name = "NAME", length = 300)
    private String name;

    @Column(name = "CODE", length = 3)
    private String code;

    @Column(name = "SYSID", length = 4)
    private String sysid;

    @Column(name = "SYSTEMS", length = 10)
    private String systems;

    @Column(name = "SYSTEM_NAME", length = 300)
    private String systemName;

    @Column(name = "ROLETYPE")
    private Integer roletype = 0;

    @Override
    public String getAuthority() {
        return name;
    }
}
