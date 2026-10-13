package com.multimart.web;

import com.multimart.exception.BusinessException;
import com.multimart.exception.NotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.FlashMap;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.support.RequestContextUtils;

/**
 * Xử lý lỗi cho các controller trả về view (package com.multimart.web).
 */
@ControllerAdvice(basePackages = "com.multimart.web")
@Slf4j
public class GlobalExceptionHandler {

    @ExceptionHandler(BusinessException.class)
    public ModelAndView handleBusiness(BusinessException ex, HttpServletRequest request) {
        return redirectBackWithError(ex.getMessage(), request);
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ModelAndView handleUploadSize(MaxUploadSizeExceededException ex, HttpServletRequest request) {
        return redirectBackWithError("Dung lượng file vượt quá giới hạn cho phép (5MB/ảnh)", request);
    }

    @ExceptionHandler(NotFoundException.class)
    public ModelAndView handleNotFound(NotFoundException ex, HttpServletRequest request) {
        ModelAndView mv = new ModelAndView("error/404");
        mv.setStatus(HttpStatus.NOT_FOUND);
        mv.addObject("message", ex.getMessage());
        return mv;
    }

    private ModelAndView redirectBackWithError(String message, HttpServletRequest request) {
        String referer = request.getHeader("Referer");
        if (referer != null && !referer.isBlank() && referer.contains(request.getServerName())) {
            FlashMap flashMap = RequestContextUtils.getOutputFlashMap(request);
            if (flashMap != null) flashMap.put("error", message);
            return new ModelAndView("redirect:" + referer);
        }
        ModelAndView mv = new ModelAndView("error/business");
        mv.setStatus(HttpStatus.BAD_REQUEST);
        mv.addObject("message", message);
        return mv;
    }
}
