package org.fintech.finpay.core.idempotency;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.stereotype.Component;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Base64;

@Component
public class IdempotencyRequestHasher {

    private final ObjectMapper objectMapper;

    public IdempotencyRequestHasher(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper.copy()
                .findAndRegisterModules()
                .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
    }

    public String hash(Object requestBody) {
        try {
            byte[] canonicalBody = objectMapper.writeValueAsBytes(objectMapper.valueToTree(requestBody));
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(canonicalBody);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(digest);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("Request body cannot be serialized for idempotency", exception);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
