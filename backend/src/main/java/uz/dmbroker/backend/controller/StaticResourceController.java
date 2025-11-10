package uz.dmbroker.backend.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class StaticResourceController {

    /**
     * Map the certificate-not-found error page
     */
    @GetMapping("/certificate-not-found")
    public String certificateNotFound() {
        return "certificate-not-found.html";
    }
    
    /**
     * Map the certificate-error error page
     */
    @GetMapping("/certificate-error") 
    public String certificateError() {
        return "certificate-error.html";
    }
    
    /**
     * Handle direct QR code links from deklarantlar.uz/verify/CERTIFICATENUMBER
     * Redirects to backend endpoint
     */
    @GetMapping("/verify/{certificateNumber}")
    public String verifyRedirect() {
        return "forward:/certificate/direct-download/{certificateNumber}";
    }
} 