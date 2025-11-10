package uz.dmbroker.backend.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import uz.dmbroker.backend.entity.ForgetPassword;

import java.util.Optional;

@Repository
public interface ForgetPasswordRepo extends JpaRepository<ForgetPassword, String> {
    Optional<ForgetPassword> findByUsername(String username);
    Optional<ForgetPassword> findByUsernameAndConfirmText(String username, String confirmText);
}
