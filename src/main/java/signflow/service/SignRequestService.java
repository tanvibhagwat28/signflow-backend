package com.signflow.service;

import java.util.List;

import com.signflow.dto.request.SendSignRequestRequest;
import com.signflow.dto.response.SignRequestResponse;
import com.signflow.entity.User;

/**
 * Sign-request workflow: create a tokenised request, email the recipient,
 * and expose lookups.
 */
public interface SignRequestService {

    SignRequestResponse sendSignRequest(Long documentId, SendSignRequestRequest request, User sender);

    List<SignRequestResponse> getMySentRequests(User sender);
}
