package com.stockflowai.modules.admin.service;

import com.stockflowai.common.dto.PagedResponse;
import com.stockflowai.modules.admin.entity.AuditLog;
import com.stockflowai.modules.admin.repository.AuditLogRepository;
import com.stockflowai.modules.auth.entity.User;
import com.stockflowai.modules.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AdminService {
    private final UserRepository userRepository;
    private final AuditLogRepository auditLogRepository;

    public PagedResponse<User> getAllUsers(int page, int size) {
        Page<User> users = userRepository.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt")));
        return new PagedResponse<>(
                users.getContent(),
                users.getNumber(),
                users.getSize(),
                users.getTotalElements(),
                users.getTotalPages(),
                users.isLast()
        );
    }
    
    @Transactional
    public void deleteUser(String id) {
        userRepository.deleteById(id);
    }
    
    public PagedResponse<AuditLog> getAuditLogs(int page, int size) {
        Page<AuditLog> logs = auditLogRepository.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "timestamp")));
        return new PagedResponse<>(
                logs.getContent(),
                logs.getNumber(),
                logs.getSize(),
                logs.getTotalElements(),
                logs.getTotalPages(),
                logs.isLast()
        );
    }
    
    @Transactional
    public void logAction(String username, String action, String resource, String details, String ipAddress) {
        AuditLog log = AuditLog.builder()
                .username(username)
                .action(action)
                .resource(resource)
                .details(details)
                .ipAddress(ipAddress)
                .build();
        auditLogRepository.save(log);
    }
}
