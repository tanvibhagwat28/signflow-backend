package com.signflow.dto.response;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * API representation of a Signature (uploaded image asset or placed signature).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SignatureResponse {

    private Long id;
    private Long documentId;
    private Long signerId;
    private String signerName;
    private String signatureImagePath;
    private Integer pageNumber;
    private Float xCoordinate;
    private Float yCoordinate;
    private LocalDateTime signedAt;
    private LocalDateTime createdAt;
}
