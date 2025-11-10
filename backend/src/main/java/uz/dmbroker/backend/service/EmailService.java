package uz.dmbroker.backend.service;

public interface EmailService {
    void sendPasswordResetEmail(String to, String code);
} 