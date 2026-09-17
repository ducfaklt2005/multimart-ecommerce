package com.multimart.util;

import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

public final class CodeGenerator {

    private static final String ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyMMdd");

    private CodeGenerator() {
    }

    /** Mã đơn hàng dạng MM250921A7K2Q. */
    public static String orderCode() {
        return "MM" + LocalDate.now().format(DATE) + random(5);
    }

    public static String checkoutGroup() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public static String random(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            sb.append(ALPHABET.charAt(RANDOM.nextInt(ALPHABET.length())));
        }
        return sb.toString();
    }
}
