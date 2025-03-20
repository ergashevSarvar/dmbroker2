package uz.dmbroker.backend.service;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import java.util.Optional;
import uz.dmbroker.backend.entity.User;

public interface UserService {
    User save(User user);
    Optional<User> findByUsername(String username);
}
