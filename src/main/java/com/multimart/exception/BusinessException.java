package com.multimart.exception;

/**
 * Lỗi nghiệp vụ có thông điệp hiển thị được cho người dùng (hết hàng, voucher hết hạn, ...).
 */
public class BusinessException extends RuntimeException {

    public BusinessException(String message) {
        super(message);
    }
}
