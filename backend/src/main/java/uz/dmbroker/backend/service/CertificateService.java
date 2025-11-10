package uz.dmbroker.backend.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uz.dmbroker.backend.dto.CertificateDTO;
import uz.dmbroker.backend.entity.Certificate;
import uz.dmbroker.backend.entity.User;
import uz.dmbroker.backend.repository.CertificateRepository;
import uz.dmbroker.backend.repository.UserRepository;

import java.text.SimpleDateFormat;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class CertificateService {

    @Autowired
    private CertificateRepository certificateRepository;

    @Autowired
    private UserRepository userRepository;

    // Lock for thread safety when generating certificate numbers
    private final ReentrantLock certificateNumberLock = new ReentrantLock();
    
    // Certificate prefix
    private static final String CERTIFICATE_PREFIX = "AA2025";
    
    // Pattern to extract sequence number from certificate number
    private static final Pattern CERTIFICATE_NUMBER_PATTERN = Pattern.compile("AA2025(\\d+)");

    /**
     * Get certificate information for a user
     * 
     * @param username The username of the user
     * @return Map with certificate data and education completion status
     */
    
    @Transactional
    public Map<String, Object> getUserCertificateInfo(String username) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            Optional<User> userOpt = userRepository.findByUsername(username);
            if (!userOpt.isPresent()) {
                return result;
            }
            
            User user = userOpt.get();
            boolean isEducationFinished = user.getEducationFinished() == 1;
            result.put("isEducationFinished", isEducationFinished);
            result.put("userFullName", user.getFullName());
            result.put("lastName", user.getLastName());
            result.put("firstName", user.getFirstName());
            result.put("fatherName", user.getFatherName());
            
            // Get existing certificates for this user
            List<Certificate> certificates = certificateRepository.findByUserIdAndIsdeleted(user.getId(), 0);
            
            // If user has completed education but doesn't have a certificate, create one automatically
            if (isEducationFinished && certificates.isEmpty()) {
                System.out.println("User " + user.getUsername() + " has completed education but doesn't have a certificate. Creating one...");
                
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
                
                // Generate certificate for the user
                CertificateDTO newCertificate = generateCertificate(user.getId(), startDate, finishDate);
                
                if (newCertificate != null) {
                    // Fetch the newly created certificate
                    certificates = certificateRepository.findByUserIdAndIsdeleted(user.getId(), 0);
                    System.out.println("Certificate created successfully with number: " + newCertificate.getCertificateNumber());
                } else {
                    System.err.println("Failed to create certificate for user: " + user.getUsername());
                }
            }
            
            if (!certificates.isEmpty()) {
                List<Map<String, Object>> certificatesList = new ArrayList<>();
                
                for (Certificate certificate : certificates) {
                    Map<String, Object> certificateMap = new HashMap<>();
                    certificateMap.put("id", certificate.getId());
                    certificateMap.put("certificateNumber", certificate.getCertificateNumber());
                    certificateMap.put("startDate", certificate.getStartDate());
                    certificateMap.put("finishDate", certificate.getFinishDate());
                    
                    certificatesList.add(certificateMap);
                }
                
                result.put("certificates", certificatesList);
            } else {
                result.put("certificates", new ArrayList<>());
            }
            
            return result;
        } catch (Exception e) {
            e.printStackTrace();
            return result;
        }
    }
    
    /**
     * Generate a certificate for a user
     * 
     * @param userId The ID of the user
     * @param startDate The start date of the certificate
     * @param finishDate The finish date of the certificate
     * @return CertificateDTO containing certificate information
     */
    @Transactional
    public CertificateDTO generateCertificate(String userId, Date startDate, Date finishDate) {
        try {
            // Check if user exists
            Optional<User> userOpt = userRepository.findById(userId);
            if (!userOpt.isPresent()) {
                return null;
            }
            
            User user = userOpt.get();
            
            // Check if user already has an active certificate
            List<Certificate> existingCertificates = certificateRepository.findByUserIdAndIsdeleted(userId, 0);
            if (!existingCertificates.isEmpty()) {
                // Return the existing certificate data
                Certificate existingCertificate = existingCertificates.get(0);
                System.out.println("User already has a certificate with number: " + existingCertificate.getCertificateNumber());
                return convertToCertificateDTO(existingCertificate, user);
            }
            
            // Generate a unique certificate number
            String certificateNumber = generateUniqueCertificateNumber();
            System.out.println("Generated new certificate number: " + certificateNumber);
            
            // Create and save new certificate
            Certificate certificate = new Certificate();
            certificate.setUserId(userId);
            certificate.setCertificateNumber(certificateNumber);
            certificate.setStartDate(startDate);
            certificate.setFinishDate(finishDate);
            certificate.setIsdeleted(0); // Not deleted
            
            // Set audit information
            certificate.setInstime(Instant.now());
            certificate.setInsuser(user.getUsername());
            
            certificateRepository.save(certificate);
            
            return convertToCertificateDTO(certificate, user);
            
        } catch (Exception e) {
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * Generate a unique certificate number in format "AA2025" + sequence number (e.g., AA20250001)
     * This method will check the database for the last used certificate number and increment it by 1
     * 
     * @return A unique certificate number
     */
    private String generateUniqueCertificateNumber() {
        // Use a lock to ensure thread safety
        certificateNumberLock.lock();
        try {
            // Find all certificates to determine the highest sequence number
            List<Certificate> allCertificates = certificateRepository.findAll();
            
            // Track the highest sequence number found
            int highestSequence = 0;
            
            // Look through all certificates to find the highest sequence number
            for (Certificate cert : allCertificates) {
                String certNumber = cert.getCertificateNumber();
                if (certNumber != null && certNumber.startsWith(CERTIFICATE_PREFIX)) {
                    // Extract the sequence number
                    Matcher matcher = CERTIFICATE_NUMBER_PATTERN.matcher(certNumber);
                    if (matcher.matches()) {
                        try {
                            int sequence = Integer.parseInt(matcher.group(1));
                            if (sequence > highestSequence) {
                                highestSequence = sequence;
                            }
                        } catch (NumberFormatException e) {
                            // Skip invalid certificate numbers
                            System.err.println("Invalid certificate number format: " + certNumber);
                        }
                    }
                }
            }
            
            // Increment the highest sequence number by 1
            int newSequence = highestSequence + 1;
            System.out.println("Highest certificate sequence found: " + highestSequence + ", new sequence: " + newSequence);
            
            // Format the certificate number with leading zeros (e.g., AA20250001)
            String certificateNumber = String.format("%s%05d", CERTIFICATE_PREFIX, newSequence);
            
            // Double-check that this number doesn't already exist in the database
            while (certificateRepository.existsByCertificateNumber(certificateNumber)) {
                System.out.println("Certificate number " + certificateNumber + " already exists, incrementing...");
                newSequence++;
                certificateNumber = String.format("%s%05d", CERTIFICATE_PREFIX, newSequence);
            }
            
            return certificateNumber;
        } finally {
            certificateNumberLock.unlock();
        }
    }
    
    /**
     * Convert Certificate entity to CertificateDTO
     * 
     * @param certificate The Certificate entity
     * @param user The User entity
     * @return CertificateDTO
     */
    private CertificateDTO convertToCertificateDTO(Certificate certificate, User user) {
        CertificateDTO dto = new CertificateDTO();
        dto.setId(certificate.getId());
        dto.setCertificateNumber(certificate.getCertificateNumber());
        dto.setStartDate(certificate.getStartDate());
        dto.setFinishDate(certificate.getFinishDate());
        dto.setUserFullName(user.getFullName());
        return dto;
    }
} 