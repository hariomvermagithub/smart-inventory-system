package com.stockflowai.modules.admin.service;

import com.stockflowai.common.dto.PagedResponse;
import com.stockflowai.modules.admin.entity.AuditLog;
import com.stockflowai.modules.admin.repository.AuditLogRepository;
import com.stockflowai.modules.auth.entity.User;
import com.stockflowai.modules.auth.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;

@ExtendWith(MockitoExtension.class)
@DisplayName("AdminService Unit Tests")
class AdminServiceTest {

    @Mock private UserRepository userRepository;
    @Mock private AuditLogRepository auditLogRepository;

    @InjectMocks
    private AdminService adminService;

    private User testUser;
    private AuditLog testLog;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id("user-123")
                .username("jane_doe")
                .email("jane@example.com")
                .build();

        testLog = AuditLog.builder()
                .id(1L)
                .username("jane_doe")
                .action("LOGIN")
                .resource("AUTH")
                .details("Logged in successfully")
                .ipAddress("127.0.0.1")
                .build();
    }

    @Nested
    @DisplayName("getAllUsers()")
    class GetAllUsers {
        @Test
        @DisplayName("should return paged users sorted by createdAt")
        void shouldReturnPagedUsers() {
            PageRequest pageRequest = PageRequest.of(0, 10, Sort.by(Sort.Direction.DESC, "createdAt"));
            Page<User> userPage = new PageImpl<>(List.of(testUser), pageRequest, 1);
            given(userRepository.findAll(pageRequest)).willReturn(userPage);

            PagedResponse<User> result = adminService.getAllUsers(0, 10);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).getUsername()).isEqualTo("jane_doe");
            then(userRepository).should().findAll(pageRequest);
        }
    }

    @Nested
    @DisplayName("deleteUser()")
    class DeleteUser {
        @Test
        @DisplayName("should call deleteById on userRepository")
        void shouldDeleteUser() {
            adminService.deleteUser("user-123");

            then(userRepository).should().deleteById("user-123");
        }
    }

    @Nested
    @DisplayName("getAuditLogs()")
    class GetAuditLogs {
        @Test
        @DisplayName("should return paged audit logs sorted by timestamp")
        void shouldReturnPagedLogs() {
            PageRequest pageRequest = PageRequest.of(0, 20, Sort.by(Sort.Direction.DESC, "timestamp"));
            Page<AuditLog> logPage = new PageImpl<>(List.of(testLog), pageRequest, 1);
            given(auditLogRepository.findAll(pageRequest)).willReturn(logPage);

            PagedResponse<AuditLog> result = adminService.getAuditLogs(0, 20);

            assertThat(result.getContent()).hasSize(1);
            assertThat(result.getContent().get(0).getAction()).isEqualTo("LOGIN");
            then(auditLogRepository).should().findAll(pageRequest);
        }
    }

    @Nested
    @DisplayName("logAction()")
    class LogAction {
        @Test
        @DisplayName("should build and save a new audit log")
        void shouldSaveAuditLog() {
            given(auditLogRepository.save(any(AuditLog.class))).willAnswer(inv -> inv.getArgument(0));

            adminService.logAction("jane_doe", "LOGIN", "AUTH", "Logged in successfully", "127.0.0.1");

            then(auditLogRepository).should().save(argThat(log ->
                log.getUsername().equals("jane_doe") &&
                log.getAction().equals("LOGIN") &&
                log.getResource().equals("AUTH") &&
                log.getDetails().equals("Logged in successfully") &&
                log.getIpAddress().equals("127.0.0.1")
            ));
        }
    }
}
