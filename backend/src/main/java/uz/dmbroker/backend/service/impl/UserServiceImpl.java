package uz.dmbroker.backend.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import uz.dmbroker.backend.entity.User;
import uz.dmbroker.backend.repository.UserRepo;
import uz.dmbroker.backend.service.UserService;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepo userRepo;

    @Override
    public User save(User user) {
        return userRepo.save(user);
    }

    @Override
    public Optional<User> findByUsername(String username) {
        return userRepo.findByUsername(username);
    }

    @Override
    public Optional<User> findByUsernameIgnoreCase(String username) {
        return userRepo.findByUsernameIgnoreCase(username);
    }

    @Override
    public boolean existsByUsername(String username) {
        return userRepo.findByUsername(username).isPresent();
    }

    @Override
    public boolean existsByEmail(String email) {
        return userRepo.findByEmail(email).isPresent();
    }

    @Override
    public boolean existsByUsernameIgnoreCase(String username) {
        return userRepo.findByUsernameIgnoreCase(username).isPresent();
    }

    @Override
    public boolean existsByEmailIgnoreCase(String email) {
        return userRepo.findByEmailIgnoreCase(email).isPresent();
    }

    @Override
    public boolean existsByPinfl(String pinfl) {
        return userRepo.findByPinfl(pinfl).isPresent();
    }

    @Override
    public List<User> findAll() {
        return userRepo.findAll();
    }
}
