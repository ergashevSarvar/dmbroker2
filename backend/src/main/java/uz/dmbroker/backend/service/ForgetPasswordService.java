package uz.dmbroker.backend.service;

import uz.dmbroker.backend.entity.ForgetPassword;

public interface ForgetPasswordService {
    ForgetPassword createForgetPasswordRequest(String username);
    boolean verifyForgetPasswordCode(String username, String code);
    void resetPassword(String username, String code, String newPassword);
} 