package com.signflow.dto.response;

import java.time.LocalDateTime;

import com.signflow.entity.DocumentStatus;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * ================================================================
 *  DocumentResponse – API representation of a Document.
 *  Owner is flattened to id/name/email so no entity (and no lazy
 *  association) is ever serialized directly.
 * ================================================================
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentResponse {

    private Long id;
    private String name;
    private String originalFileName;
    private String storedFileName;
    private String contentType;
    private Long size;
    private DocumentStatus status;
    private boolean deleted;
    private LocalDateTime uploadDate;

    private Long uploadedById;
    private String uploadedByName;
    private String uploadedByEmail;

    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
