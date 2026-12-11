package org.delcom.ifs25018springbootcampuslost;

import org.delcom.ifs25018springbootcampuslost.usecase.AuthUseCase;

import org.delcom.ifs25018springbootcampuslost.adapter.repository.UserRepository;
import org.delcom.ifs25018springbootcampuslost.domain.entity.Role;
import org.delcom.ifs25018springbootcampuslost.domain.entity.User;
import org.delcom.ifs25018springbootcampuslost.domain.exception.ValidationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthUseCaseTest {

    private AuthUseCase authUseCase;

    @BeforeEach
    void setUp() {
        authUseCase = new AuthUseCase(new UserRepository());
    }

    @Test
    void registerLoginAndRejectDuplicates() throws Exception {
        User user = authUseCase.register("andi", "rahasia123", "Andi");
        assertEquals(Role.USER, user.getRole());

        User loggedIn = authUseCase.login("andi", "rahasia123");
        assertEquals(user.getId(), loggedIn.getId());

        assertThrows(ValidationException.class, () -> authUseCase.register("andi", "rahasia123", "Andi"));
        assertThrows(ValidationException.class, () -> authUseCase.login("andi", "salah"));
        assertThrows(ValidationException.class, () -> authUseCase.login("tidakada", "rahasia123"));
    }

    @Test
    void registerValidation() {
        assertThrows(ValidationException.class, () -> authUseCase.register(null, "rahasia123", "Nama"));
        assertThrows(ValidationException.class, () -> authUseCase.register(" ", "rahasia123", "Nama"));
        assertThrows(ValidationException.class, () -> authUseCase.register("user", null, "Nama"));
        assertThrows(ValidationException.class, () -> authUseCase.register("user", "abc", "Nama"));
        assertThrows(ValidationException.class, () -> authUseCase.register("user", "rahasia123", null));
        assertThrows(ValidationException.class, () -> authUseCase.register("user", "rahasia123", " "));
    }

    @Test
    void loginValidation() {
        assertThrows(ValidationException.class, () -> authUseCase.login(null, "x"));
        assertThrows(ValidationException.class, () -> authUseCase.login(" ", "x"));
        assertThrows(ValidationException.class, () -> authUseCase.login("user", null));
        assertThrows(ValidationException.class, () -> authUseCase.login("user", ""));
    }

    @Test
    void ensureRootAdminCreatesOnce() throws Exception {
        User root = authUseCase.ensureRootAdmin("admin", "admin");
        assertEquals(Role.ADMIN, root.getRole());
        assertTrue(root.isAdmin());

        User again = authUseCase.ensureRootAdmin("admin", "admin");
        assertEquals(root.getId(), again.getId());

        assertThrows(ValidationException.class, () -> authUseCase.ensureRootAdmin(null, "x"));
        assertThrows(ValidationException.class, () -> authUseCase.ensureRootAdmin(" ", "x"));
        assertThrows(ValidationException.class, () -> authUseCase.ensureRootAdmin("admin", null));
        assertThrows(ValidationException.class, () -> authUseCase.ensureRootAdmin("admin", ""));
    }
}

