package com.signflow.dto.request;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Request body for POST /documents/{id}/sign.
 *
 * Coordinates use the PDF coordinate system: origin (0,0) is the
 * BOTTOM-LEFT of the page, units are PDF points (1 pt = 1/72 inch).
 *
 * signatureId is optional: if omitted, the signer's most recently
 * uploaded signature image is used.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SignDocumentRequest {

    @Schema(description = "1-based page number to place the signature on", example = "1")
    @NotNull(message = "pageNumber is required")
    @Min(value = 1, message = "pageNumber must be at least 1")
    private Integer pageNumber;

    @Schema(description = "X coordinate (PDF points from left edge)", example = "200")
    @NotNull(message = "xCoordinate is required")
    private Float xCoordinate;

    @Schema(description = "Y coordinate (PDF points from bottom edge)", example = "300")
    @NotNull(message = "yCoordinate is required")
    private Float yCoordinate;

    @Schema(description = "Optional id of a previously uploaded signature image", example = "5")
    private Long signatureId;
}
