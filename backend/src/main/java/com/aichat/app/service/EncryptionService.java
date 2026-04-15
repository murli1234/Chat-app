package com.aichat.app.service;

import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;

@Slf4j
@Service
public class EncryptionService {

    @Value("${app.encryption.enabled:true}")
    private boolean enabled;

    @Value("${app.encryption.key:}")
    private String secretKeyString;

    private static final String ALGORITHM = "AES";
    private static final String CIPHER_TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int GCM_IV_LENGTH = 12;
    private static final int GCM_TAG_LENGTH = 128;

    private SecretKeySpec secretKey;

    @PostConstruct
    public void init() {
        if (!enabled) {
            log.info("Message encryption is currently disabled by application configuration.");
            return;
        }
        if (secretKeyString == null || secretKeyString.trim().isEmpty() || secretKeyString.length() < 16) {
            log.error("CRITICAL FATAL: Encryption enabled but APP_ENCRYPTION_KEY is missing or suspiciously weak (<16 chars).");
            throw new IllegalArgumentException("Encryption configuration validation failed on startup.");
        }
        
        byte[] keyBytes = secretKeyString.getBytes(StandardCharsets.UTF_8);
        byte[] validKeyBytes = new byte[32]; 
        System.arraycopy(keyBytes, 0, validKeyBytes, 0, Math.min(keyBytes.length, 32));
        this.secretKey = new SecretKeySpec(validKeyBytes, ALGORITHM);
        
        log.info("Message encryption verified and securely enabled.");
    }

    public String encrypt(String plainText) {
        if (!enabled || plainText == null || plainText.isEmpty()) {
            return plainText;
        }
        try {
            byte[] iv = new byte[GCM_IV_LENGTH];
            new SecureRandom().nextBytes(iv);
            
            Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION);
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH, iv));
            
            byte[] cipherText = cipher.doFinal(plainText.getBytes(StandardCharsets.UTF_8));
            
            byte[] payload = new byte[iv.length + cipherText.length];
            System.arraycopy(iv, 0, payload, 0, iv.length);
            System.arraycopy(cipherText, 0, payload, iv.length, cipherText.length);
            
            return Base64.getEncoder().encodeToString(payload);
        } catch (Exception e) {
            log.error("Fatal encryption masking fault during payload mutation.");
            throw new RuntimeException("Encryption fault", e);
        }
    }

    public String decrypt(String cipherText) {
        if (!enabled || cipherText == null || cipherText.isEmpty()) {
            return cipherText;
        }
        try {
            byte[] payload = Base64.getDecoder().decode(cipherText);
            
            if (payload.length < GCM_IV_LENGTH) {
                return cipherText; 
            }
            
            byte[] iv = new byte[GCM_IV_LENGTH];
            System.arraycopy(payload, 0, iv, 0, GCM_IV_LENGTH);

            byte[] encrypted = new byte[payload.length - GCM_IV_LENGTH];
            System.arraycopy(payload, GCM_IV_LENGTH, encrypted, 0, encrypted.length);

            Cipher cipher = Cipher.getInstance(CIPHER_TRANSFORMATION);
            cipher.init(Cipher.DECRYPT_MODE, secretKey, new GCMParameterSpec(GCM_TAG_LENGTH, iv));
            
            return new String(cipher.doFinal(encrypted), StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return cipherText;
        } catch (Exception e) {
            log.warn("Corrupted or mis-matched secret validation during decrypt attempt. Plaintext failsafe returned safely.");
            return cipherText;
        }
    }
}
