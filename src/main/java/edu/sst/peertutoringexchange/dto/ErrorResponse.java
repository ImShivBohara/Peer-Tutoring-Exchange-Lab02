package edu.sst.peertutoringexchange.dto;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Standardized JSON error payload returned by GlobalExceptionHandler.
 */
public class ErrorResponse {

    private Integer status;
    private String message;
    private String path;
    private Map<String, String> errors;

    public ErrorResponse() {
        this.errors = new LinkedHashMap<>();
    }

    public ErrorResponse(Integer status, String message, String path, Map<String, String> errors) {
        this.status = status;
        this.message = message;
        this.path = path;
        this.errors = errors == null ? new LinkedHashMap<>() : new LinkedHashMap<>(errors);
    }

    public Integer getStatus() {
        return status;
    }

    public void setStatus(Integer status) {
        this.status = status;
    }

    public String getMessage() {
        return message;
    }

    public void setMessage(String message) {
        this.message = message;
    }

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public Map<String, String> getErrors() {
        return errors;
    }

    public void setErrors(Map<String, String> errors) {
        this.errors = errors == null ? new LinkedHashMap<>() : new LinkedHashMap<>(errors);
    }
}
