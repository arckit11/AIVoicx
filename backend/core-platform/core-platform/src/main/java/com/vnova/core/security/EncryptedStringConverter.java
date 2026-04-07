package com.vnova.core.security;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import jakarta.annotation.PostConstruct;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import java.util.Base64;

@Converter
@Component
public class EncryptedStringConverter implements AttributeConverter<String, String> {
    private static AesEncryptionUtil aesUtil;

    @Autowired
    private EncryptionProperties encryptionProperties;

    @PostConstruct
    public void init() {
        byte[] keyBytes = Base64.getDecoder().decode(encryptionProperties.getEncryptionKey());
        aesUtil = new AesEncryptionUtil(keyBytes);
    }

    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null || attribute.isEmpty())
            return attribute;
        // Prevent double encryption: check if already base64 and decryptable
        try {
            String decrypted = aesUtil.decrypt(attribute);
            // If decrypt succeeds, assume already encrypted
            return attribute;
        } catch (AesEncryptionUtil.EncryptionException e) {
            // Not encrypted, proceed
        }
        // No logging of plaintext or key
        return aesUtil.encrypt(attribute);
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null || dbData.isEmpty())
            return dbData;
        try {
            // No logging of decrypted values
            return aesUtil.decrypt(dbData);
        } catch (AesEncryptionUtil.EncryptionException e) {
            // Handle decryption error safely: return null or throw
            return null;
        }
    }
}
