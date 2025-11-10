package uz.dmbroker.backend.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.core.io.InputStreamResource;
import org.springframework.core.io.ByteArrayResource;
import uz.dmbroker.backend.entity.Course;
import uz.dmbroker.backend.entity.CourseMaterial;
import uz.dmbroker.backend.entity.User;
import uz.dmbroker.backend.repository.CourseRepository;
import uz.dmbroker.backend.repository.CourseMaterialRepository;
import uz.dmbroker.backend.repository.UserRepository;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.util.*;

@RestController
@RequestMapping("/course")
@RequiredArgsConstructor
// CORS is now configured globally to avoid duplication
public class CourseController {

    private final CourseRepository courseRepository;
    private final CourseMaterialRepository courseMaterialRepository;
    private final UserRepository userRepository;
    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024; // 10MB
    private static final String BASE_UPLOAD_DIR = "backend/material";

    // Helper method to create a consistent set of CORS headers
    private HttpHeaders createCorsHeaders() {
        HttpHeaders headers = new HttpHeaders();
        
        // No need to add CORS headers here as they are now handled globally by CorsFilter
        // Just add other headers if needed
        return headers;
    }

    @GetMapping("/courses")
    public ResponseEntity<List<Course>> getAllCourses() {
        return ResponseEntity.ok(courseRepository.findAll());
    }

    @GetMapping("/curriculum/{bobId}")
    public ResponseEntity<?> getCourseCurriculum(@PathVariable String bobId) {
        try {
            List<Course> courses = courseRepository.findByBobId(bobId);
            
            if (courses.isEmpty()) {
                return ResponseEntity.notFound().build();
            }

            Map<String, Object> response = new HashMap<>();
            response.put("id", bobId);
            response.put("title", getBobTitle(bobId));
            response.put("topics", courses.stream()
                .map(course -> {
                    Map<String, Object> topic = new HashMap<>();
                    topic.put("id", course.getId());
                    topic.put("courseIndex", course.getCourseIndex());
                    topic.put("title", course.getCourseName());
                    topic.put("total", course.getTotal());
                    topic.put("lecture", course.getLecture());
                    topic.put("practical", course.getPractical());
                    return topic;
                })
                .toList());

            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.internalServerError().body("Xatolik yuz berdi: " + e.getMessage());
        }
    }
    
    private String getBobTitle(String bobId) {
        return switch (bobId) {
            case "1" -> "I. BOJXONA NAZORATI VA RASMIYLASHTIRUVINI TASHKIL ETISH YO'NALISHI";
            case "2" -> "II. BOJXONA QIYMATI VA BOJXONA TO'LOVLARI YO'NALISHI";
            case "3" -> "III. BOJXONA STATISTIKASI YO'NALISHI";
            case "4" -> "IV. BOJXONA EKSPERTIZASI YO'NALISHI";
            case "5" -> "V. BOJXONA HUQUQI YO'NALISHI";
            default -> "Bo'lim " + bobId;
        };
    }

    @PostMapping("/upload-material/{courseId}")
    public ResponseEntity<?> uploadMaterial(@PathVariable Long courseId,
                                          @RequestParam("file") MultipartFile file,
                                          @RequestParam("fileType") String fileType) {
        try {
            // Check if material already exists - using findAll instead of findOne to handle multiple records
            List<CourseMaterial> existingMaterials = courseMaterialRepository.findAllByCourseIdAndFileType(courseId, fileType);
            
            // If we found any existing materials, delete them all
            if (!existingMaterials.isEmpty()) {
                for (CourseMaterial existingMaterial : existingMaterials) {
                    // Delete existing file from filesystem
                    try {
                        Path existingFilePath = Paths.get(existingMaterial.getFilePath());
                        Files.deleteIfExists(existingFilePath);
                    } catch (Exception e) {
                        // Just log the error but continue
                        System.err.println("Error deleting file: " + e.getMessage());
                    }
                    
                    // Delete material from database completely
                    courseMaterialRepository.delete(existingMaterial);
                    
                    // Log the deletion for troubleshooting
                    System.out.println("Deleted existing material: " + existingMaterial.getId() + 
                                      " for courseId: " + courseId + ", fileType: " + fileType);
                }
            }

            // Create base directory if it doesn't exist
            Path baseDir = Paths.get(System.getProperty("user.dir"), "backend", "material", fileType);
            Files.createDirectories(baseDir);

            // Save new file
            String fileName = file.getOriginalFilename();
            Path filePath = baseDir.resolve(fileName);
            Files.copy(file.getInputStream(), filePath, StandardCopyOption.REPLACE_EXISTING);

            // Create and save new material
            CourseMaterial material = new CourseMaterial();
            material.setCourseId(courseId);
            material.setFileType(fileType);
            material.setFileName(fileName);
            material.setFilePath(filePath.toString());
            material.setFileSize(file.getSize());
            material.setIsdeleted(0); // Always set as not deleted for new materials
            
            CourseMaterial savedMaterial = courseMaterialRepository.save(material);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Material successfully uploaded",
                "data", savedMaterial
            ));
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", "Failed to upload material: " + e.getMessage()
            ));
        }
    }

    @GetMapping("/check-payment")
    public ResponseEntity<?> checkPaymentStatus() {
        try {
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            String currentUser = authentication.getName();

            Optional<User> userOptional = userRepository.findByUsername(currentUser);
            if (userOptional.isEmpty()) {
                return ResponseEntity.badRequest().body(Map.of(
                    "success", false,
                    "message", "Foydalanuvchi topilmadi"
                ));
            }

            User user = userOptional.get();
            boolean isPaid = user.getIsPiad() == 1;

            return ResponseEntity.ok(Map.of(
                "success", true,
                "isPaid", isPaid
            ));

        } catch (Exception e) {
            return ResponseEntity.internalServerError().body(Map.of(
                "success", false,
                "message", "Xatolik yuz berdi: " + e.getMessage()
            ));
        }
    }

    @GetMapping("/material/{courseId}/{fileType}")
    public ResponseEntity<?> getCourseMaterial(@PathVariable String courseId, @PathVariable String fileType) {
        try {
            System.out.println("Requesting material for courseId: " + courseId + ", fileType: " + fileType);
            
            Long courseIdLong;
            try {
                courseIdLong = Long.parseLong(courseId);
            } catch (NumberFormatException e) {
                System.err.println("Invalid courseId format: " + courseId);
                HttpHeaders headers = createCorsHeaders();
                return ResponseEntity.ok()
                    .headers(headers)
                    .body(Map.of(
                        "success", false,
                        "message", "Noto'g'ri kurs identifikatori"
                    ));
            }

            System.out.println("Searching for material with courseId: " + courseIdLong + ", fileType: " + fileType);
            // Use findAllByCourseIdAndFileType and get the first non-deleted item
            List<CourseMaterial> materials = courseMaterialRepository.findAllByCourseIdAndFileType(courseIdLong, fileType);
            
            if (materials.isEmpty()) {
                System.out.println("No material found for courseId: " + courseIdLong);
                HttpHeaders headers = createCorsHeaders();
                return ResponseEntity.ok()
                    .headers(headers)
                    .body(Map.of(
                        "success", false,
                        "message", "Ma'lumot topilmadi"
                    ));
            }

            // Find the first non-deleted material
            CourseMaterial courseMaterial = null;
            for (CourseMaterial material : materials) {
                if (material.getIsdeleted() == 0) {
                    courseMaterial = material;
                    break;
                }
            }
            
            // If all materials are deleted
            if (courseMaterial == null) {
                System.out.println("All materials are marked as deleted");
                HttpHeaders headers = createCorsHeaders();
                return ResponseEntity.ok()
                    .headers(headers)
                    .body(Map.of(
                        "success", false,
                        "message", "Ma'lumot o'chirilgan"
                    ));
            }
            
            System.out.println("Found material: " + courseMaterial.getFileName() + " at path: " + courseMaterial.getFilePath());
            
            // Check if file exists
            Path filePath = Paths.get(courseMaterial.getFilePath());
            if (!Files.exists(filePath)) {
                System.out.println("Physical file not found at path: " + courseMaterial.getFilePath());
                
                // Check if the path needs to be adjusted
                String alternativePath = "C:/Coding/dmbroker/" + courseMaterial.getFilePath();
                Path altPath = Paths.get(alternativePath);
                if (Files.exists(altPath)) {
                    System.out.println("Found file at alternative path: " + alternativePath);
                    courseMaterial.setFilePath(alternativePath);
                    courseMaterialRepository.save(courseMaterial);
                } else {
                    HttpHeaders headers = createCorsHeaders();
                    return ResponseEntity.ok()
                        .headers(headers)
                        .body(Map.of(
                            "success", false,
                            "message", "Fayl topilmadi",
                            "details", "Path checked: " + filePath
                        ));
                }
            }

            // Add the file size in MB to the response for debugging
            String fileSize = "Unknown";
            try {
                Path path = Paths.get(courseMaterial.getFilePath());
                if (Files.exists(path)) {
                    long sizeInBytes = Files.size(path);
                    double sizeInMB = sizeInBytes / (1024.0 * 1024.0);
                    fileSize = String.format("%.2f MB", sizeInMB);
                }
            } catch (Exception e) {
                System.err.println("Error getting file size: " + e.getMessage());
            }
            
            // Create a detailed response with debugging information
            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("data", courseMaterial);
            response.put("fileExists", Files.exists(Paths.get(courseMaterial.getFilePath())));
            response.put("fileSize", fileSize);
            response.put("absolutePath", new File(courseMaterial.getFilePath()).getAbsolutePath());
            
            HttpHeaders headers = createCorsHeaders();
            
            return ResponseEntity.ok()
                .headers(headers)
                .body(response);
        } catch (Exception e) {
            System.err.println("Error in getCourseMaterial: " + e.getMessage());
            e.printStackTrace();
            HttpHeaders headers = createCorsHeaders();
            return ResponseEntity.ok()
                .headers(headers)
                .body(Map.of(
                    "success", false,
                    "message", "Xatolik yuz berdi: " + e.getMessage(),
                    "stackTrace", Arrays.toString(e.getStackTrace())
                ));
        }
    }

    @GetMapping("/download/{courseId}/{fileType}")
    public ResponseEntity<?> downloadMaterial(@PathVariable String courseId, @PathVariable String fileType, 
                                              @RequestParam(required = false) String token) {
        try {
            System.out.println("Download request for courseId: " + courseId + ", fileType: " + fileType);
            
            // Check authentication
            Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
            if (authentication == null || !authentication.isAuthenticated()) {
                if (token != null && !token.isEmpty()) {
                    // If token is provided in URL parameter, we could validate it here
                    // This is a simplified approach - in production, you would want to properly validate the token
                    System.out.println("Token provided in URL: " + token.substring(0, Math.min(10, token.length())) + "...");
                } else {
                    System.err.println("Unauthorized access attempt");
                    HttpHeaders headers = createCorsHeaders();
                    return ResponseEntity.status(401)
                        .headers(headers)
                        .body("Unauthorized access");
                }
            }

            Long courseIdLong;
            try {
                courseIdLong = Long.parseLong(courseId);
            } catch (NumberFormatException e) {
                System.err.println("Invalid courseId format: " + courseId);
                HttpHeaders headers = createCorsHeaders();
                return ResponseEntity.badRequest()
                    .headers(headers)
                    .body("Noto'g'ri kurs identifikatori");
            }

            Optional<CourseMaterial> material = courseMaterialRepository.findByCourseIdAndFileType(courseIdLong, fileType);
            
            if (material.isEmpty()) {
                System.out.println("No material found for courseId: " + courseIdLong);
                HttpHeaders headers = createCorsHeaders();
                return ResponseEntity.notFound()
                    .headers(headers)
                    .build();
            }

            CourseMaterial courseMaterial = material.get();
            System.out.println("Found material: " + courseMaterial.getFileName());
            
            if (courseMaterial.getIsdeleted() == 1) {
                System.out.println("Material is marked as deleted");
                HttpHeaders headers = createCorsHeaders();
                return ResponseEntity.notFound()
                    .headers(headers)
                    .build();
            }

            Path path = Paths.get(courseMaterial.getFilePath());
            if (!Files.exists(path)) {
                System.out.println("Physical file not found at path: " + path);
                
                // Try an alternative path
                String alternativePath = "C:/Coding/dmbroker/" + courseMaterial.getFilePath();
                Path altPath = Paths.get(alternativePath);
                if (Files.exists(altPath)) {
                    System.out.println("Found file at alternative path: " + alternativePath);
                    path = altPath;
                    courseMaterial.setFilePath(alternativePath);
                    courseMaterialRepository.save(courseMaterial);
                } else {
                    HttpHeaders headers = createCorsHeaders();
                    return ResponseEntity.notFound()
                        .headers(headers)
                        .build();
                }
            }

            // Read the file into memory to avoid file locking issues
            byte[] fileContent = Files.readAllBytes(path);

            String contentType;
            // pptx papkasida PDF fayllar saqlanadi, shuning uchun Content-Type ni PDF qilamiz
            if (fileType.equalsIgnoreCase("pdf") || fileType.equalsIgnoreCase("pptx")) {
                contentType = "application/pdf";
                System.out.println("Setting content type to PDF for fileType: " + fileType);
            } else {
                contentType = "application/octet-stream";
            }
            
            HttpHeaders headers = createCorsHeaders();
            headers.setContentType(MediaType.parseMediaType(contentType));
            headers.setContentLength(fileContent.length);
            headers.set(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + courseMaterial.getFileName() + "\"");
            // Add cache control to prevent caching issues
            headers.setCacheControl("no-cache, no-store, must-revalidate");
            headers.setPragma("no-cache");
            headers.setExpires(0);
            
            ByteArrayResource resource = new ByteArrayResource(fileContent);
            
            return ResponseEntity.ok()
                .headers(headers)
                .body(resource);
                
        } catch (Exception e) {
            System.err.println("Error in downloadMaterial: " + e.getMessage());
            e.printStackTrace();
            HttpHeaders headers = createCorsHeaders();
            return ResponseEntity.internalServerError()
                .headers(headers)
                .body("Xatolik yuz berdi: " + e.getMessage());
        }
    }
} 