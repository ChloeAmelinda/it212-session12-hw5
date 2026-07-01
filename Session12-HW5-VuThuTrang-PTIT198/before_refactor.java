package com.bank.account.service.impl;

import com.bank.account.dto.AccountRequestDTO;
import com.bank.account.dto.AccountResponseDTO;
import com.bank.account.entity.Account;
import com.bank.account.repository.AccountRepository;
import com.bank.account.service.AccountService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Random;

@Service
@RequiredArgsConstructor
public class AccountServiceImpl implements AccountService {

    private final AccountRepository accountRepository;

    @Override
    @Transactional
    public AccountResponseDTO createAccount(AccountRequestDTO request) {
        
        // Code Smell: Logic validation nghiệp vụ nằm chung trong Service (Vi phạm SRP)
        if (accountRepository.existsByCitizenId(request.getCitizenId())) {
            // Code Smell: Ném RuntimeException trực tiếp, chưa có Global Exception Handler chuẩn hóa JSON
            throw new IllegalArgumentException("CCCD đã được sử dụng để đăng ký tài khoản");
        }
        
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
