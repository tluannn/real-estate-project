package com.devcamp.realestate.exception;

import com.devcamp.realestate.dto.ErrorResponse;
import jakarta.validation.ConstraintViolationException;
import java.util.LinkedHashMap;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/** Đổi mọi lỗi thành cùng một dạng JSON: { message, errors }. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(ApiException.class)
    public ResponseEntity<ErrorResponse> handleApi(ApiException e) {
        return build(e.getStatus(), e.getMessage(), Map.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleBody(MethodArgumentNotValidException e) {
        Map<String, String> errors = new LinkedHashMap<>();
        e.getBindingResult().getFieldErrors().forEach(f -> errors.putIfAbsent(f.getField(),
                f.isBindingFailure() ? "Giá trị không hợp lệ" : f.getDefaultMessage()));
        return build(HttpStatus.BAD_REQUEST, "Dữ liệu chưa hợp lệ", errors);
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraint(ConstraintViolationException e) {
        Map<String, String> errors = new LinkedHashMap<>();
        e.getConstraintViolations().forEach(v -> errors.putIfAbsent(v.getPropertyPath().toString(), v.getMessage()));
        return build(HttpStatus.BAD_REQUEST, "Dữ liệu chưa hợp lệ", errors);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException e) {
        return build(HttpStatus.BAD_REQUEST, "Tham số '" + e.getName() + "' không hợp lệ", Map.of());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadable(Exception e) {
        return build(HttpStatus.BAD_REQUEST, "Dữ liệu gửi lên sai định dạng", Map.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErrorResponse> handleIntegrity(DataIntegrityViolationException e) {
        String cause = String.valueOf(e.getMostSpecificCause().getMessage());
        log.warn("Vi phạm ràng buộc dữ liệu: {}", cause);
        String text = cause.toLowerCase();
        if (text.contains("foreign key constraint") || text.contains("referential integrity")) {
            return build(HttpStatus.BAD_REQUEST, "Dữ liệu liên kết không tồn tại hoặc đang được sử dụng", Map.of());
        }
        if (text.contains("out of range") || text.contains("data truncation") || text.contains("too long")) {
            return build(HttpStatus.BAD_REQUEST, "Giá trị nhập vào vượt quá giới hạn cho phép", Map.of());
        }
        if (text.contains("duplicate") || text.contains("unique")) {
            return build(HttpStatus.CONFLICT, "Dữ liệu bị trùng với dữ liệu đã có", Map.of());
        }
        return build(HttpStatus.BAD_REQUEST, "Dữ liệu chưa hợp lệ", Map.of());
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ErrorResponse> handleTooLarge(MaxUploadSizeExceededException e) {
        return build(HttpStatus.PAYLOAD_TOO_LARGE, "Ảnh vượt quá 5 MB", Map.of());
    }

    @ExceptionHandler(NoResourceFoundException.class)
    public ResponseEntity<ErrorResponse> handleNoResource(NoResourceFoundException e) {
        return build(HttpStatus.NOT_FOUND, "Không tìm thấy đường dẫn", Map.of());
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethod(HttpRequestMethodNotSupportedException e) {
        return build(HttpStatus.METHOD_NOT_ALLOWED, "Phương thức không được hỗ trợ", Map.of());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleDenied(AccessDeniedException e) {
        return build(HttpStatus.FORBIDDEN, "Bạn không có quyền thực hiện thao tác này", Map.of());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErrorResponse> missingParameter(MissingServletRequestParameterException e) {
        String message = switch (e.getParameterName()) {
            case "provinceId" -> "Vui lòng chọn tỉnh/thành phố";
            case "districtId" -> "Vui lòng chọn quận/huyện";
            default -> "Thiếu tham số bắt buộc: " + e.getParameterName();
        };
        return build(HttpStatus.BAD_REQUEST, message, Map.of(e.getParameterName(), message));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleOther(Exception e) {
        log.error("Lỗi chưa xử lý", e);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Máy chủ gặp lỗi, vui lòng thử lại", Map.of());
    }

    private ResponseEntity<ErrorResponse> build(HttpStatus status, String message, Map<String, String> errors) {
        return ResponseEntity.status(status).body(new ErrorResponse(message, errors));
    }
}
