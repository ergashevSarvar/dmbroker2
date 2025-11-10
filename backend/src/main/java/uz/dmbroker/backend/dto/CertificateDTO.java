package uz.dmbroker.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * DTO for transferring Certificate data to the client
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CertificateDTO {
    private String id;
    private String certificateNumber;
    private Date startDate;
    private Date finishDate;
    private String userFullName;
} 