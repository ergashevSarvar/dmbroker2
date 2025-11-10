package uz.dmbroker.backend.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import uz.dmbroker.backend.dto.CertificateDTO;
import uz.dmbroker.backend.entity.Certificate;
import uz.dmbroker.backend.entity.User;
import uz.dmbroker.backend.repository.CertificateRepository;
import uz.dmbroker.backend.repository.UserRepository;
import uz.dmbroker.backend.service.CertificateService;
import org.springframework.web.servlet.view.RedirectView;

import javax.imageio.ImageIO;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Calendar;
import java.util.Date;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/certificate")
public class CertificateController {

    @Autowired
    private CertificateService certificateService;
    
    @Autowired
    private CertificateRepository certificateRepository;
    
    @Autowired
    private UserRepository userRepository;

    /**
     * Endpoint to get the current user's certificate information
     * @return Response with user certificate details and education completion status
     */
    @GetMapping("/user-certificate")
    public ResponseEntity<?> getUserCertificateInfo() {
        try {
            // Get the current authenticated user
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String username = authentication.getName();
            
            Map<String, Object> result = certificateService.getUserCertificateInfo(username);
            
            if (result.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "User not found"
                ));
            }
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "data", result
            ));
            
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error fetching certificate information: " + e.getMessage()
            ));
        }
    }
    
    /**
     * Endpoint to verify certificate by certificate number - publicly accessible
     * @param certificateNumber the certificate number
     * @return Certificate details for the given certificate number
     */
    @GetMapping("/verify/{certificateNumber}")
    public ResponseEntity<?> verifyCertificate(@PathVariable String certificateNumber) {
        try {
            System.out.println("Verifying certificate: " + certificateNumber);
            
            // Find certificate by certificate number
            Optional<Certificate> certificateOpt = certificateRepository.findByCertificateNumberAndIsdeleted(certificateNumber, 0);
            
            if (!certificateOpt.isPresent()) {
                System.out.println("Certificate not found: " + certificateNumber);
                return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "Certificate not found"
                ));
            }
            
            Certificate certificate = certificateOpt.get();
            
            // Find certificate owner
            Optional<User> userOpt = userRepository.findById(certificate.getUserId());
            
            if (!userOpt.isPresent()) {
                System.out.println("User not found for certificate: " + certificateNumber);
                return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "Certificate owner not found"
                ));
            }
            
            User user = userOpt.get();
            
            // Create response data
            Map<String, Object> certificateData = Map.of(
                "id", certificate.getId(),
                "certificateNumber", certificate.getCertificateNumber(),
                "startDate", certificate.getStartDate(),
                "finishDate", certificate.getFinishDate(),
                "userFullName", user.getFullName(),
                "lastName", user.getLastName() != null ? user.getLastName() : "",
                "firstName", user.getFirstName() != null ? user.getFirstName() : "",
                "fatherName", user.getFatherName() != null ? user.getFatherName() : "",
                "isValid", true
            );
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "data", certificateData
            ));
            
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.ok(Map.of(
                "success", false,
                "message", "Error verifying certificate: " + e.getMessage()
            ));
        }
    }
    
    /**
     * Endpoint to manually generate a certificate for a user (admin only)
     * @param userId the ID of the user
     * @return Response with the generated certificate
     */
    @PostMapping("/generate/{userId}")
    public ResponseEntity<?> generateCertificate(@PathVariable String userId) {
        try {
            // Check if user exists
            Optional<User> userOptional = userRepository.findById(userId);
            if (!userOptional.isPresent()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "User not found"
                ));
            }
            
            // Get the admin user who is generating the certificate
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String adminUsername = authentication.getName();
            
            // Set education_finished=1 for this user
            User user = userOptional.get();
            user.setEducationFinished(1);
            userRepository.save(user);
            
            // Set start date to today
            Date startDate = Date.from(LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant());
            
            // Get finish date from user object instead of static date
            Date finishDate;
            if (user.getFinishDate() != null) {
                finishDate = user.getFinishDate();
            } else {
                // Fallback to default date if user doesn't have finish date set
                Calendar calendar = Calendar.getInstance();
                calendar.clear();
                calendar.set(2025, Calendar.APRIL, 28); // Month is 0-based in Calendar, so April is 3
                finishDate = calendar.getTime();
            }
            System.out.println("finishDate: " + finishDate);
            
            CertificateDTO certificate = certificateService.generateCertificate(userId, startDate, finishDate);
            
            if (certificate == null) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Certificate could not be generated"
                ));
            }
            
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Certificate generated successfully",
                "data", certificate
            ));
            
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Error generating certificate: " + e.getMessage()
            ));
        }
    }

    /**
     * Endpoint to directly download certificate as an image by certificate number
     * @param certificateNumber the certificate number
     * @return Certificate as JPEG image
     */
    @GetMapping(value = "/download-image/{certificateNumber}", produces = MediaType.IMAGE_JPEG_VALUE)
    public ResponseEntity<byte[]> downloadCertificateImage(@PathVariable String certificateNumber) {
        try {
            System.out.println("Downloading certificate image: " + certificateNumber);
            
            // Find certificate by certificate number
            Optional<Certificate> certificateOpt = certificateRepository.findByCertificateNumberAndIsdeleted(certificateNumber, 0);
            
            if (!certificateOpt.isPresent()) {
                System.out.println("Certificate not found: " + certificateNumber);
                return ResponseEntity.notFound().build();
            }
            
            Certificate certificate = certificateOpt.get();
            
            // Find certificate owner
            Optional<User> userOpt = userRepository.findById(certificate.getUserId());
            
            if (!userOpt.isPresent()) {
                System.out.println("User not found for certificate: " + certificateNumber);
                return ResponseEntity.notFound().build();
            }
            
            User user = userOpt.get();
            
            // Generate certificate image
            byte[] imageBytes = generateCertificateImage(certificate, user);
            
            if (imageBytes == null) {
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
            }
            
            // Return image with appropriate headers for proper cross-origin download
            return ResponseEntity
                    .ok()
                    .header("Content-Type", MediaType.IMAGE_JPEG_VALUE)
                    .header("Content-Disposition", "attachment; filename=\"certificate-" + certificateNumber + ".jpg\"")
                    .header("Cache-Control", "no-cache, no-store, must-revalidate")
                    .header("Pragma", "no-cache")
                    .header("Expires", "0")
                    .header("Access-Control-Allow-Origin", "*")
                    .header("Access-Control-Allow-Methods", "GET, OPTIONS")
                    .header("Access-Control-Allow-Headers", "Content-Type")
                    .body(imageBytes);
            
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }
    
    /**
     * Helper method to generate certificate image
     * @param certificate the certificate entity
     * @param user the user entity
     * @return certificate image as byte array
     */
    private byte[] generateCertificateImage(Certificate certificate, User user) {
        try {
            // Load certificate background from resources
            BufferedImage background = loadImage("/static/images/sertificate/sertificate.png");
            if (background == null) {
                System.err.println("Background image not found");
                return null;
            }
            
            // Create a new image with same dimensions
            BufferedImage certificateImage = new BufferedImage(
                    background.getWidth(), 
                    background.getHeight(),
                    BufferedImage.TYPE_INT_RGB
            );
            
            // Get graphics context
            Graphics2D g2d = certificateImage.createGraphics();
            
            // Enable anti-aliasing for better quality
            g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2d.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            
            // Draw background
            g2d.drawImage(background, 0, 0, null);
            
            // Load logo images
            BufferedImage logoLeft = loadImage("/static/images/sertificate/logo_left.png");
            BufferedImage logoRight = loadImage("/static/images/sertificate/logo_right.png");
            
            if (logoLeft != null) {
                g2d.drawImage(logoLeft, 150, 100, 120, 120, null);
            }
            
            if (logoRight != null) {
                g2d.drawImage(logoRight, background.getWidth() - 270, 100, 120, 120, null);
            }
            
            // Setup fonts
            Font titleFont = new Font("Times New Roman", Font.BOLD, 48);
            Font subtitleFont = new Font("Times New Roman", Font.ITALIC, 24);
            Font idFont = new Font("Times New Roman", Font.PLAIN, 20);
            Font nameFont = new Font("Times New Roman", Font.BOLD, 32);
            Font bodyFont = new Font("Times New Roman", Font.ITALIC, 24);
            Font footerFont = new Font("Times New Roman", Font.PLAIN, 16);
            
            // Draw title
            g2d.setColor(Color.BLACK);
            g2d.setFont(titleFont);
            drawCenteredString(g2d, "SERTIFIKAT", background.getWidth() / 2, 150, titleFont);
            
            // Draw subtitle
            g2d.setFont(subtitleFont);
            drawCenteredString(g2d, "Bojxona rasmiylashtiruvchi bo'yicha mutaxassis", background.getWidth() / 2, 190, subtitleFont);
            
            // Draw certificate ID
            g2d.setFont(idFont);
            drawCenteredString(g2d, "ID: " + certificate.getCertificateNumber(), background.getWidth() / 2, 260, idFont);
            
            // Draw horizontal line
            g2d.setColor(Color.GRAY);
            g2d.fillRect(background.getWidth() / 2 - 120, 280, 240, 2);
            
            // Draw name
            g2d.setColor(Color.BLACK);
            g2d.setFont(nameFont);
            String fullName = user.getFullName();
            if (user.getLastName() != null && user.getFirstName() != null) {
                fullName = user.getLastName() + " " + user.getFirstName();
                if (user.getFatherName() != null) {
                    fullName += " " + user.getFatherName();
                }
            }
            drawCenteredString(g2d, fullName, background.getWidth() / 2, 330, nameFont);
            
            // Draw body text
            g2d.setFont(bodyFont);
            drawCenteredString(g2d, "Bojxona qo'mitasi tomonidan tasdiqlangan o'quv rejasi asosida", background.getWidth() / 2, 400, bodyFont);
            drawCenteredString(g2d, "malaka oshirish kursini muvoffaqiyatli tamomladi.", background.getWidth() / 2, 430, bodyFont);
            
            // Draw footer
            g2d.setFont(footerFont);
            g2d.drawString("\"DM BROKE SERVIS\" MCHJning", 80, background.getHeight() - 100);
            g2d.drawString("direktori", 80, background.getHeight() - 80);
            
            // Draw date on the right
            SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy");
            // Use user's finish date instead of certificate's finish date
            Date dateToDisplay = user.getFinishDate() != null ? user.getFinishDate() : certificate.getFinishDate();
            String formattedDate = dateFormat.format(dateToDisplay);
            int dateWidth = g2d.getFontMetrics().stringWidth(formattedDate);
            g2d.drawString("D.A.Yuldashev", background.getWidth() - 200, background.getHeight() - 100);
            g2d.drawString(formattedDate, background.getWidth() - dateWidth - 80, background.getHeight() - 80);
            
            // Draw QR code placeholder (in real implementation, use a QR code generation library)
            int qrSize = 90;
            int qrX = background.getWidth() / 2 - qrSize / 2;
            int qrY = background.getHeight() - 150;
            
            // Draw QR code background
            g2d.setColor(Color.WHITE);
            g2d.fillRect(qrX - 5, qrY - 5, qrSize + 10, qrSize + 10);
            
            // Draw QR code border
            g2d.setColor(Color.BLACK);
            g2d.drawRect(qrX - 5, qrY - 5, qrSize + 10, qrSize + 10);
            
            // Draw a simplified QR code pattern
            g2d.setColor(Color.BLACK);
            for (int x = 0; x < qrSize; x += 5) {
                for (int y = 0; y < qrSize; y += 5) {
                    if (Math.random() > 0.6) {
                        g2d.fillRect(qrX + x, qrY + y, 4, 4);
                    }
                }
            }
            
            // Add QR code corners (finder patterns)
            g2d.fillRect(qrX, qrY, 20, 20);
            g2d.fillRect(qrX + qrSize - 20, qrY, 20, 20);
            g2d.fillRect(qrX, qrY + qrSize - 20, 20, 20);
            
            g2d.setColor(Color.WHITE);
            g2d.fillRect(qrX + 3, qrY + 3, 14, 14);
            g2d.fillRect(qrX + qrSize - 17, qrY + 3, 14, 14);
            g2d.fillRect(qrX + 3, qrY + qrSize - 17, 14, 14);
            
            g2d.setColor(Color.BLACK);
            g2d.fillRect(qrX + 6, qrY + 6, 8, 8);
            g2d.fillRect(qrX + qrSize - 14, qrY + 6, 8, 8);
            g2d.fillRect(qrX + 6, qrY + qrSize - 14, 8, 8);
            
            // Add text under QR - update URL scheme
            g2d.setFont(new Font("Arial", Font.BOLD, 10));
            g2d.drawString("Tekshirish: deklarantlar.uz/qr/" + certificate.getCertificateNumber(), qrX - 80, qrY + qrSize + 15);
            
            // Cleanup
            g2d.dispose();
            
            // Convert to byte array (JPEG format)
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            ImageIO.write(certificateImage, "jpg", outputStream);
            
            return outputStream.toByteArray();
            
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * Helper method to load image from resources
     * @param path resource path
     * @return BufferedImage or null if not found
     */
    private BufferedImage loadImage(String path) {
        try {
            // Try loading from file system first
            try {
                String rootPath = System.getProperty("user.dir");
                File file = new File(rootPath + "/src/main/resources" + path);
                if (file.exists()) {
                    return ImageIO.read(file);
                }
            } catch (Exception e) {
                System.err.println("Failed to load image from file system: " + e.getMessage());
            }
            
            // Try loading from classpath
            try (InputStream is = getClass().getResourceAsStream(path)) {
                if (is != null) {
                    return ImageIO.read(is);
                }
            } catch (Exception e) {
                System.err.println("Failed to load image from classpath: " + e.getMessage());
            }
            
            System.err.println("Could not find image: " + path);
            return null;
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * Helper method to draw centered string
     * @param g2d graphics context
     * @param text text to draw
     * @param centerX center x position
     * @param y y position
     * @param font font to use
     */
    private void drawCenteredString(Graphics2D g2d, String text, int centerX, int y, Font font) {
        FontMetrics metrics = g2d.getFontMetrics(font);
        int x = centerX - (metrics.stringWidth(text) / 2);
        g2d.drawString(text, x, y);
    }

    /**
     * Endpoint that redirects directly to image download - handles QR code URL
     * This bypasses the frontend completely for direct certificate download
     * @param certificateNumber the certificate number
     * @return Redirect to image download
     */
    @GetMapping(value = "/direct-download/{certificateNumber}")
    public RedirectView directDownloadCertificate(@PathVariable String certificateNumber) {
        try {
            System.out.println("Direct download request for certificate: " + certificateNumber);
            
            // First verify if certificate exists
            Optional<Certificate> certificateOpt = certificateRepository.findByCertificateNumberAndIsdeleted(certificateNumber, 0);
            
            if (!certificateOpt.isPresent()) {
                System.out.println("Certificate not found for direct download: " + certificateNumber);
                // Redirect to the frontend with error parameter
                return new RedirectView("/certificate-not-found?id=" + certificateNumber);
            }
            
            // If certificate exists, redirect to the download-image endpoint
            return new RedirectView("/certificate/download-image/" + certificateNumber);
            
        } catch (Exception e) {
            e.printStackTrace();
            // Redirect to the frontend with error parameter
            return new RedirectView("/certificate-error?id=" + certificateNumber);
        }
    }
} 