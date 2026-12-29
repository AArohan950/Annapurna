// Copyright (c) 2026 Shashank Singh
// SPDX-License-Identifier: MIT

package com.example.annapurna;

import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

import javax.crypto.Cipher;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.SecretKeySpec;

/**
 * Optional passphrase based AES/GCM/NoPadding encryption for exported Annapurna
 * backups stored on shared drives. Uses PBKDF2WithHmacSHA256 with random salt
 * and IV per backup file. Compatible with API 24+.
 */
public final class EncryptedBackupUtil {

    public static final String ENVELOPE_PREFIX = "ANNAPURNA_ENC_V1:";
    private static final int SALT_BYTES = 16;
    private static final int IV_BYTES = 12;
    private static final int ITERATIONS = 120_000;
    private static final int KEY_BITS = 256;
    private static final int GCM_TAG_BITS = 128;

    private EncryptedBackupUtil() {
    }

    public static boolean isEncryptedPayload(String payload) {
        return payload != null && payload.startsWith(ENVELOPE_PREFIX);
    }

    public static String encryptUtf8(String plaintext, char[] passphrase) throws Exception {
        if (plaintext == null || passphrase == null || passphrase.length == 0) {
            throw new IllegalArgumentException("Plaintext and passphrase must not be empty");
        }
        SecureRandom random = new SecureRandom();
        byte[] salt = new byte[SALT_BYTES];
        byte[] iv = new byte[IV_BYTES];
        random.nextBytes(salt);
        random.nextBytes(iv);

        SecretKeySpec key = deriveKey(passphrase, salt);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.ENCRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
        byte[] ciphertext = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));

        return ENVELOPE_PREFIX
                + Base64.encodeToString(salt, Base64.NO_WRAP) + ":"
                + Base64.encodeToString(iv, Base64.NO_WRAP) + ":"
                + Base64.encodeToString(ciphertext, Base64.NO_WRAP);
    }

    public static String decryptUtf8(String envelope, char[] passphrase) throws Exception {
        if (!isEncryptedPayload(envelope) || passphrase == null || passphrase.length == 0) {
            throw new IllegalArgumentException("Invalid encrypted payload or passphrase");
        }
        String body = envelope.substring(ENVELOPE_PREFIX.length());
        String[] parts = body.split(":");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Malformed encrypted backup envelope");
        }
        byte[] salt = Base64.decode(parts[0], Base64.NO_WRAP);
        byte[] iv = Base64.decode(parts[1], Base64.NO_WRAP);
        byte[] ciphertext = Base64.decode(parts[2], Base64.NO_WRAP);

        SecretKeySpec key = deriveKey(passphrase, salt);
        Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
        cipher.init(Cipher.DECRYPT_MODE, key, new GCMParameterSpec(GCM_TAG_BITS, iv));
        byte[] plainBytes = cipher.doFinal(ciphertext);
        return new String(plainBytes, StandardCharsets.UTF_8);
    }

    private static SecretKeySpec deriveKey(char[] passphrase, byte[] salt) throws Exception {
        PBEKeySpec spec = new PBEKeySpec(passphrase, salt, ITERATIONS, KEY_BITS);
        try {
            SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
            byte[] encoded = factory.generateSecret(spec).getEncoded();
            return new SecretKeySpec(encoded, "AES");
        } finally {
            spec.clearPassword();
        }
    }
}
