# Mã nguồn sau khi Refactor

## 1. DTO Trả về Lỗi chuẩn hóa (ErrorResponse.java)
```java
package com.bank.account.dto;

import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class ErrorResponse {
    private LocalDateTime timestamp;
    private int status;
    private String error;
    private String message;
    private String path;
}
```

## 2. Lỗi nghiệp vụ Custom (BusinessException.java)
```java
package com.bank.account.exception;

public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
```

## 3. Global Exception Handler (GlobalExceptionHandler.java)
```java
package com.bank.account.exception;

import com.bank.account.dto.ErrorResponse;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;

@RestControllerAdvice
@Slf4j
public class GlobalExceptionHandler {

    /**
     * Bắt lỗi nghiệp vụ (BusinessException)
     */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(BusinessException ex, HttpServletRequest request) {
        log.error("Business validation failed for path {}: {}", request.getRequestURI(), ex.getMessage());
        ErrorResponse error = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error(HttpStatus.BAD_REQUEST.getReasonPhrase())
                .message(ex.getMessage())
                .path(request.getRequestURI())
                .build();
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }

    /**
     * Bắt lỗi Validation đầu vào từ @Valid (MethodArgumentNotValidException)
     */
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleValidationException(MethodArgumentNotValidException ex, HttpServletRequest request) {
        String errorMessage = ex.getBindingResult().getAllErrors().get(0).getDefaultMessage();
        log.error("Data validation failed for path {}: {}", request.getRequestURI(), errorMessage);
        
        ErrorResponse error = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.BAD_REQUEST.value())
                .error("Validation Error")
                .message(errorMessage)
                .path(request.getRequestURI())
                .build();
        return new ResponseEntity<>(error, HttpStatus.BAD_REQUEST);
    }
    
    /**
     * Bắt các lỗi RuntimeException chưa lường trước
     */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleGlobalException(Exception ex, HttpServletRequest request) {
        log.error("Unexpected error for path {}: ", request.getRequestURI(), ex);
        ErrorResponse error = ErrorResponse.builder()
                .timestamp(LocalDateTime.now())
                .status(HttpStatus.INTERNAL_SERVER_ERROR.value())
                .error(HttpStatus.INTERNAL_SERVER_ERROR.getReasonPhrase())
                .message("Lỗi hệ thống. Vui lòng thử lại sau.")
                .path(request.getRequestURI())
                .build();
        return new ResponseEntity<>(error, HttpStatus.INTERNAL_SERVER_ERROR);
    }
}
```

## 4. Tách lớp Validation (AccountValidator.java)
```java
package com.bank.account.validation;

import com.bank.account.dto.AccountRequestDTO;
import com.bank.account.exception.BusinessException;
import com.bank.account.repository.AccountRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AccountValidator {
    
    private final AccountRepository accountRepository;
    
    public void validateRegistration(AccountRequestDTO request) {
        log.info("Starting business validation for CitizenId: {}", request.getCitizenId());
        
        if (accountRepository.existsByCitizenId(request.getCitizenId())) {
            log.warn("Validation failed: CitizenId {} already exists.", request.getCitizenId());
            throw new BusinessException("CCCD đã được sử dụng để đăng ký tài khoản");
        }
        
        if (accountRepository.existsByEmail(request.getEmail())) {
            log.warn("Validation failed: Email {} already exists.", request.getEmail());
            throw new BusinessException("Email đã được sử dụng");
        }
        
        if (accountRepository.existsByPhone(request.getPhone())) {
            log.warn("Validation failed: Phone {} already exists.", request.getPhone());
            throw new BusinessException("Số điện thoại đã được sử dụng");
        }
        
        log.info("Business validation passed successfully.");
    }
}
```

## 5. Lớp Service sau Refactor (AccountServiceImpl.java)
```java
package com.bank.account.service.impl;

import com.bank.account.dto.AccountRequestDTO;
import com.bank.account.dto.AccountResponseDTO;
import com.bank.account.entity.Account;
import com.bank.account.repository.AccountRepository;
import com.bank.account.service.AccountService;
import com.bank.account.validation.AccountValidator;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Slf4j
public class AccountServiceImpl implements AccountService {

    private final AccountRepository accountRepository;
    private final AccountValidator accountValidator; // Inject lớp validation

    @Override
    @Transactional
    public AccountResponseDTO createAccount(AccountRequestDTO request) {
        log.info("Processing account registration for: {}", request.getFullName());
        
        // 1. Validation đã được đẩy ra lớp riêng
        accountValidator.validateRegistration(request);
        
        // 2. Logic nghiệp vụ chính
        String generatedAccountNumber = generateAccountNumber();
        
        Account account = new Account();
        account.setFullName(request.getFullName());
        account.setPhone(request.getPhone());
        account.setEmail(request.getEmail());
        account.setCitizenId(request.getCitizenId());
        account.setAccountNumber(generatedAccountNumber);
        account.setStatus("PENDING");
        account.setCreatedAt(LocalDateTime.now());
        
        Account savedAccount = accountRepository.save(account);
        
        log.info("Account created successfully with AccountId: {}", savedAccount.getAccountId());
        
        return AccountResponseDTO.builder()
                .accountId(savedAccount.getAccountId())
                .accountNumber(savedAccount.getAccountNumber())
                .status(savedAccount.getStatus())
                .build();
    }
    
    private String generateAccountNumber() {
        Random rnd = new Random();
        int number = 1000000000 + rnd.nextInt(900000000);
        return String.valueOf(number);
    }
}
```
