package com.maintenance.auth.service;

import com.maintenance.auth.entity.Role;
import com.maintenance.auth.entity.User;
import com.maintenance.auth.exception.NotATenantException;
import com.maintenance.auth.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TenantAccountServiceTest {

    @Mock
    private UserRepository users;

    @Mock
    private PasswordEncoder encoder;

    private TenantAccountService service() {
        return new TenantAccountService(users, encoder);
    }

    @Test
    void returnsExistingTenantWithoutCreatingAccount() {
        User tenant = new User("john.doe@outlook.com", "hash", Role.TENANT);
        when(users.findByEmailIgnoreCase("john.doe@outlook.com")).thenReturn(Optional.of(tenant));

        assertThat(service().findOrCreateTenant("  John.Doe@Outlook.com ")).isSameAs(tenant);
        verify(users, never()).save(any());
    }

    @Test
    void rejectsAdminEmail() {
        User admin = new User("admin@bloc.ro", "hash", Role.ADMIN);
        when(users.findByEmailIgnoreCase("admin@bloc.ro")).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> service().findOrCreateTenant("admin@bloc.ro"))
                .isInstanceOf(NotATenantException.class);
        verify(users, never()).save(any());
    }

    @Test
    void createsTenantWithHashedRandomPassword() {
        when(users.findByEmailIgnoreCase("new@bloc.ro")).thenReturn(Optional.empty());
        when(encoder.encode(anyString())).thenReturn("hashed");
        when(users.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        User created = service().findOrCreateTenant("New@Bloc.ro");

        ArgumentCaptor<String> raw = ArgumentCaptor.forClass(String.class);
        verify(encoder).encode(raw.capture());
        assertThat(raw.getValue()).hasSize(8);
        assertThat(created.getEmail()).isEqualTo("new@bloc.ro");
        assertThat(created.getRole()).isEqualTo(Role.TENANT);
        assertThat(created.getPasswordHash()).isEqualTo("hashed");
        assertThat(created.getId()).isNotNull();
    }

    @Test
    void generatedPasswordUsesAllowedCharacters() {
        for (int i = 0; i < 200; i++) {
            assertThat(TenantAccountService.generatePassword()).matches("[a-zA-Z0-9!$%^]{8}");
        }
    }

    @Test
    void masksEmail() {
        assertThat(TenantAccountService.maskEmail("john.doe@outlook.com")).isEqualTo("jo*****e@**********");
        assertThat(TenantAccountService.maskEmail("abcd@x.ro")).isEqualTo("ab*d@**********");
        assertThat(TenantAccountService.maskEmail("abc@x.ro")).isEqualTo("a**@**********");
        assertThat(TenantAccountService.maskEmail("a@x.ro")).isEqualTo("a@**********");
    }
}
