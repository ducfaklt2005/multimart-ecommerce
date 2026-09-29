package com.multimart.service;

import com.multimart.dto.SettingsForm;
import com.multimart.model.SystemSetting;
import com.multimart.repository.SystemSettingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Cấu hình hệ thống (key/value) có cache trong bộ nhớ.
 */
@Service
@RequiredArgsConstructor
public class SettingService {

    public static final String SITE_NAME = "site.name";
    public static final String COMMISSION_RATE = "commission.rate";
    public static final String SHIPPING_FEE = "shipping.fee";
    public static final String FREE_SHIP_THRESHOLD = "shipping.free_threshold";
    public static final String HOTLINE = "site.hotline";
    public static final String SUPPORT_EMAIL = "site.support_email";
    public static final String ADDRESS = "site.address";

    private static final Map<String, String> DEFAULTS = Map.of(
            SITE_NAME, "MultiMart",
            COMMISSION_RATE, "5",
            SHIPPING_FEE, "30000",
            FREE_SHIP_THRESHOLD, "500000",
            HOTLINE, "1900 6868",
            SUPPORT_EMAIL, "hotro@multimart.vn",
            ADDRESS, "Số 1 Đại Cồ Việt, Hai Bà Trưng, Hà Nội"
    );

    private final SystemSettingRepository repository;
    private final Map<String, String> cache = new ConcurrentHashMap<>();
    private volatile boolean loaded = false;

    private void ensureLoaded() {
        if (!loaded) {
            synchronized (this) {
                if (!loaded) {
                    repository.findAll().forEach(s -> cache.put(s.getKey(), s.getValue()));
                    loaded = true;
                }
            }
        }
    }

    public String get(String key) {
        ensureLoaded();
        return cache.getOrDefault(key, DEFAULTS.getOrDefault(key, ""));
    }

    public BigDecimal getDecimal(String key) {
        try {
            return new BigDecimal(get(key));
        } catch (NumberFormatException e) {
            return new BigDecimal(DEFAULTS.getOrDefault(key, "0"));
        }
    }

    @Transactional
    public void set(String key, String value) {
        repository.save(new SystemSetting(key, value == null ? "" : value.trim()));
        cache.put(key, value == null ? "" : value.trim());
    }

    public String getSiteName() {
        return get(SITE_NAME);
    }

    /** Tỷ lệ hoa hồng sàn, đơn vị %. */
    public BigDecimal getCommissionRate() {
        return getDecimal(COMMISSION_RATE);
    }

    public BigDecimal getShippingFee() {
        return getDecimal(SHIPPING_FEE);
    }

    public BigDecimal getFreeShipThreshold() {
        return getDecimal(FREE_SHIP_THRESHOLD);
    }

    public SettingsForm toForm() {
        SettingsForm f = new SettingsForm();
        f.setSiteName(getSiteName());
        f.setCommissionRate(getCommissionRate());
        f.setShippingFee(getShippingFee());
        f.setFreeShipThreshold(getFreeShipThreshold());
        f.setHotline(get(HOTLINE));
        f.setSupportEmail(get(SUPPORT_EMAIL));
        f.setAddress(get(ADDRESS));
        return f;
    }

    @Transactional
    public void save(SettingsForm f) {
        set(SITE_NAME, f.getSiteName());
        set(COMMISSION_RATE, f.getCommissionRate().stripTrailingZeros().toPlainString());
        set(SHIPPING_FEE, f.getShippingFee().setScale(0, java.math.RoundingMode.HALF_UP).toPlainString());
        set(FREE_SHIP_THRESHOLD, f.getFreeShipThreshold().setScale(0, java.math.RoundingMode.HALF_UP).toPlainString());
        set(HOTLINE, f.getHotline());
        set(SUPPORT_EMAIL, f.getSupportEmail());
        set(ADDRESS, f.getAddress());
    }
}
