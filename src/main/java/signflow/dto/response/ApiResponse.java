package com.signflow.dto.response;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * ================================================================
 *  ApiResponse<T> – Generic API Response Envelope
 *
 *  All controllers wrap their payload in this standard envelope.
 *  This ensures a consistent JSON structure across every endpoint:
 *
 *  {
 *    "success": true,
 *    "message": "User registered successfully",
 *    "data": { ... },
 *    "timestamp": "2024-04-15T10:30:00"
 *  }
 *
 *  @JsonInclude(NON_NULL) omits null fields (e.g., 'data' on
 *  error responses or 'errors' on success responses) to keep
 *  payloads clean.
 *
 *  Factory methods (success / error) provide a clean, readable
 *  API for controllers to build responses.
 * ================================================================
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {

    private boolean success;
    private String message;
    private T data;
    private LocalDateTime timestamp;

    // ── Factory Methods ────────────────────────────────────────

    public static <T> ApiResponse<T> success(String message, T data) {
        return ApiResponse.<T>builder()
                .success(true)
                .message(message)
                .data(data)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> success(String message) {
        return ApiResponse.<T>builder()
                .success(true)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();
    }

    public static <T> ApiResponse<T> error(String message) {
        return ApiResponse.<T>builder()
                .success(false)
                .message(message)
                .timestamp(LocalDateTime.now())
                .build();
    }
}
