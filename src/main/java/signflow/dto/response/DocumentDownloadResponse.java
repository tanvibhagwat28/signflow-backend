package com.signflow.dto.response;

import org.springframework.core.io.Resource;

import lombok.Builder;
import lombok.Getter;

/**
 * ================================================================
 *  DocumentDownloadResponse – internal carrier for a file download.
 *  Bundles the loaded Resource with the metadata the controller
 *  needs to set Content-Type and the download filename.
 * ================================================================
 */
@Getter
@Builder
public class DocumentDownloadResponse {

    private final Resource resource;
    private final String fileName;
    private final String contentType;
    private final long size;
}
