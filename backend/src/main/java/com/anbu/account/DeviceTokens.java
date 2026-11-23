package com.anbu.account;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** 기기 토큰은 DB에 SHA-256 해시로만 둔다. 토큰 자체가 무작위 256비트라 솔트는 쓰지 않는다. */
final class DeviceTokens {

    private DeviceTokens() {}

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
