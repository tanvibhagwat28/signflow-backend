package com.signflow.dto.response;

import java.time.LocalDateTime;

import com.signflow.entity.RequestStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * API representation of a SignRequest. The token is included so the
 * sender can copy the sign link; expose it only to authenticated owners.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SignRequestResponse {

    private Long id;
    private Long documentId;
    private String documentName;
    private Long senderId;
    private String senderName;
    private String recipientEmail;
    private String token;
    private RequestStatus status;
    private LocalDateTime expiresAt;
    private LocalDateTime createdAt;
}
