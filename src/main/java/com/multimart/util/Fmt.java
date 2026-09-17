package com.multimart.util;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Bean tiện ích định dạng dùng trong Thymeleaf: ${@fmt.money(x)}, ${@fmt.dateTime(x)} ...
 */
@Component("fmt")
public class Fmt {

    private static final DateTimeFormatter DATE_TIME = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

    public String money(BigDecimal value) {
        if (value == null) return "0₫";
        return String.format("%,d", value.setScale(0, java.math.RoundingMode.HALF_UP).longValue()).replace(',', '.') + "₫";
    }

    public String money(Number value) {
        if (value == null) return "0₫";
        return money(BigDecimal.valueOf(value.doubleValue()));
    }

    public String number(Number value) {
        if (value == null) return "0";
        return String.format("%,d", value.longValue()).replace(',', '.');
    }

    /** 12500 -> "12,5k"; 1500000 -> "1,5tr". Dùng cho số lượt bán. */
    public String compact(Number value) {
        if (value == null) return "0";
        long v = value.longValue();
        if (v >= 1_000_000) return trim(v / 1_000_000d) + "tr";
        if (v >= 1_000) return trim(v / 1_000d) + "k";
        return String.valueOf(v);
    }

    private String trim(double d) {
        String s = String.format("%.1f", d).replace('.', ',');
        return s.endsWith(",0") ? s.substring(0, s.length() - 2) : s;
    }

    public String dateTime(LocalDateTime value) {
        return value == null ? "" : DATE_TIME.format(value);
    }

    public String date(LocalDateTime value) {
        return value == null ? "" : DATE.format(value);
    }

    public String date(LocalDate value) {
        return value == null ? "" : DATE.format(value);
    }

    public String time(LocalDateTime value) {
        return value == null ? "" : TIME.format(value);
    }

    /** "5 phút trước", "2 giờ trước", "3 ngày trước" hoặc ngày đầy đủ. */
    public String ago(LocalDateTime value) {
        if (value == null) return "";
        Duration d = Duration.between(value, LocalDateTime.now());
        long minutes = d.toMinutes();
        if (minutes < 1) return "Vừa xong";
        if (minutes < 60) return minutes + " phút trước";
        long hours = d.toHours();
        if (hours < 24) return hours + " giờ trước";
        long days = d.toDays();
        if (days < 7) return days + " ngày trước";
        return DATE_TIME.format(value);
    }

    public String rating(double value) {
        return String.format("%.1f", value).replace('.', ',');
    }

    public String percent(BigDecimal value) {
        if (value == null) return "0%";
        return value.stripTrailingZeros().toPlainString() + "%";
    }

    /** Ẩn bớt số tài khoản: 0123456789 -> ******6789 */
    public String maskAccount(String value) {
        if (value == null || value.length() <= 4) return value;
        return "*".repeat(value.length() - 4) + value.substring(value.length() - 4);
    }
}
