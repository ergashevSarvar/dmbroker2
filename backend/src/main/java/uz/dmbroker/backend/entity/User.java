package uz.dmbroker.backend.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.UuidGenerator;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Date;
import java.util.Set;


@Entity
@Table(name = "user_m")
@EqualsAndHashCode(callSuper = false)
@AllArgsConstructor
@NoArgsConstructor
@Data
public class User extends AbstractAuditingEntity implements UserDetails {
    @Id
    @GeneratedValue(generator = "uuid4")
    @UuidGenerator
    @Column(name = "ID", length = 50)
    private String id;

    @Column(nullable = false, name = "USERNAME", length = 100)
    private String username;

    @Column(nullable = false, name = "PASSWORD", length = 100)
    private String password;

    @Column(name = "PINFL", length = 14)
    private String pinfl;

    @Column(name = "STIR", length = 20)
    private String stir;

    @Column(name = "COMPANY_NAME", length = 255)
    private String companyName;

    @Column(name = "COMPANY_TYPE", length = 50)
    private String companyType;

    @Column(name = "EDUCATION", length = 255)
    private String education;

    @Column(name = "FIRSTNAME", length = 600)
    private String firstName;

    @Column(name = "LASTNAME", length = 600)
    private String lastName;

    @Column(name = "FATHERNAME", length = 600)
    private String fatherName;

    @Column(name = "FULLNAME", length = 1800)
    private String fullName;

    @Column(name = "PASSPORT_NO", length = 10)
    private String passportNo = "";

    @Column(nullable = false, name = "PASSWORDOPEN", length = 20)
    private String passwordOpen;

    @Column(name = "PASSPORT_DATE")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @Temporal(TemporalType.DATE)
    private Date passportDate;

    @Column(name = "PASSPORT_BIRTHDATE")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @Temporal(TemporalType.DATE)
    private Date passportBirthDate;

    @Column(name = "ADDRESS", length = 600)
    private String address = "";

    @Column(name = "PHONE", length = 20)
    private String phone = "";

    @Column(name = "EMAIL", length = 100)
    private String email;

    @Column(name = "IDDEVICE", length = 50)
    private String idDevice = "";

    @Column(name = "VERSION", length = 10)
    private String version = "";

    @Column(name = "CATEGORY", length = 10)
    private String category = "";

    @Column(name = "SPECIALTY")
    private Integer specialty = 0;

    @Column(name = "CONFIRMTYPE")
    private Integer confirmType = 0;

    @Column(name = "NATIONALITY")
    private Integer nationality;

    @Column(name = "CITIZENSHIP")
    private Integer citizenship;

    @Column(name = "GENDER", length = 30)
    private String gender;

    @Column(name = "ORGANIZATION")
    private Integer organization = 0;

    @Column(name = "IS_PIAD")
    private Integer isPiad = 0;

    @Column(name = "JOBTITLE")
    private Integer jobTitle = 0;

    @Column(name = "ISCONFIRMED")
    private Integer isConfirmed = 0;

    @Column(name = "START_DATE")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @Temporal(TemporalType.DATE)
    private Date startDate;

    @Column(name = "FINISH_DATE")
    @DateTimeFormat(pattern = "yyyy-MM-dd")
    @Temporal(TemporalType.DATE)
    private Date finishDate;

    @Column(name = "EDUCATION_FINISHED")
    private Integer educationFinished = 0;

    @Column(name = "PHOTO", length = 5242880)
    @Lob
    private byte[] photo;

    @ManyToMany(fetch = FetchType.EAGER)
    @JoinTable(name = "USER_ROLES", joinColumns = @JoinColumn(name = "USER_ID"), inverseJoinColumns = @JoinColumn(name = "ROLE_ID"))
    private Set<Role> roles;

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return roles;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return true;
    }

    public String getStir() {
        return stir;
    }

    public void setStir(String stir) {
        this.stir = stir;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getCompanyType() {
        return companyType;
    }

    public void setCompanyType(String companyType) {
        this.companyType = companyType;
    }

    public String getEducation() {
        return education;
    }

    public void setEducation(String education) {
        this.education = education;
    }
}
