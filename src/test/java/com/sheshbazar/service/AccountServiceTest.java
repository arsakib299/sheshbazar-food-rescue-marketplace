package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.Seller;
import com.sheshbazar.repository.UserRepository;
import com.sheshbazar.service.notification.Notifier;
import com.sheshbazar.util.PasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccountServiceTest {
    private static final String PASSWORD = "Test-Only-Pass-1!";
    private static final String HASH = PasswordHasher.hash(PASSWORD);

    private Seller seller;
    private final List<String> sent = new ArrayList<>();
    private final List<String> otherMobiles = new ArrayList<>(List.of("01811111111"));
    private AccountService service;

    @BeforeEach
    void setUp() {
        seller = new Seller();
        seller.setId(2);
        seller.setFullName("Rafiq Ahmed");
        seller.setEmail("seller@sheshbazar.test");
        seller.setMobile("01711111111");
        seller.setMobileVerified(true);
        seller.setPasswordHash(HASH);
        // In-memory stand-in for the user table: only the methods AccountService uses are implemented.
        UserRepository users = (UserRepository) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{UserRepository.class}, (proxy, method, args) -> switch (method.getName()) {
                    case "findById" -> Optional.of(seller);
                    case "existsByMobile" -> otherMobiles.contains((String) args[0]);
                    case "updateProfile" -> {
                        seller.setFullName((String) args[1]);
                        seller.setMobile((String) args[2]);
                        seller.setMobileVerified((Boolean) args[3]);
                        yield null;
                    }
                    case "updatePassword" -> {
                        seller.setPasswordHash((String) args[1]);
                        yield null;
                    }
                    case "updateLoginState" -> null;
                    default -> throw new UnsupportedOperationException(method.getName());
                });
        Notifier notifier = (Notifier) Proxy.newProxyInstance(getClass().getClassLoader(),
                new Class<?>[]{Notifier.class}, (proxy, method, args) -> {
                    sent.add((String) args[1]);
                    return null;
                });
        TransactionManager tx = new TransactionManager(null) {
            @Override
            public <T> T inTransaction(Supplier<T> work) {
                return work.get();
            }
        };
        service = new AccountService(users, notifier, tx,
                Clock.fixed(Instant.parse("2026-11-21T06:00:00Z"), ZoneOffset.UTC));
    }

    private static Map<String, String> errors(Runnable r) {
        return assertThrows(ValidationException.class, r::run).getFieldErrors();
    }

    @Test
    void nameChangeKeepsMobileVerified() {
        AccountService.ProfileChange c = service.updateProfile(2, Map.of("fullName", "  Rafiq Hasan ", "mobile", "01711111111"));
        assertFalse(c.mobileChanged());
        assertEquals("Rafiq Hasan", seller.getFullName());
        assertTrue(seller.isMobileVerified());
        assertTrue(sent.isEmpty());
    }

    @Test
    void newMobileIsNormalisedAndMustBeVerifiedAgain() {
        AccountService.ProfileChange c = service.updateProfile(2, Map.of("fullName", "Rafiq Ahmed", "mobile", "+8801922222222"));
        assertTrue(c.mobileChanged());
        assertEquals("01922222222", seller.getMobile());
        assertFalse(seller.isMobileVerified());
        assertEquals(List.of("notify.profileUpdated"), sent);
    }

    @Test
    void profileValidation() {
        assertEquals("validation.required", errors(() -> service.updateProfile(2, Map.of("fullName", " ", "mobile", "01711111111"))).get("fullName"));
        assertEquals("validation.mobile", errors(() -> service.updateProfile(2, Map.of("fullName", "Rafiq", "mobile", "12345"))).get("mobile"));
        assertEquals("validation.mobileTaken", errors(() -> service.updateProfile(2, Map.of("fullName", "Rafiq", "mobile", "01811111111"))).get("mobile"));
        assertEquals("01711111111", seller.getMobile());
    }

    @Test
    void changesPasswordWithCorrectCurrentPassword() {
        service.changePassword(2, PASSWORD, "NewPass@2026", "NewPass@2026");
        assertTrue(PasswordHasher.verify("NewPass@2026", seller.getPasswordHash()));
        assertEquals(List.of("notify.passwordChanged"), sent);
    }

    @Test
    void passwordRules() {
        assertEquals("validation.currentPassword", errors(() -> service.changePassword(2, "wrong-one", "NewPass@2026", "NewPass@2026")).get("currentPassword"));
        assertEquals("validation.passwordLength", errors(() -> service.changePassword(2, PASSWORD, "short", "short")).get("newPassword"));
        assertEquals("validation.passwordMatch", errors(() -> service.changePassword(2, PASSWORD, "NewPass@2026", "Other@2026")).get("confirmPassword"));
        assertEquals("validation.passwordSame", errors(() -> service.changePassword(2, PASSWORD, PASSWORD, PASSWORD)).get("newPassword"));
        assertEquals("validation.required", errors(() -> service.changePassword(2, "", "NewPass@2026", "NewPass@2026")).get("currentPassword"));
        assertEquals(HASH, seller.getPasswordHash());
    }

    @Test
    void wrongCurrentPasswordsLockLikeTheLoginForm() {
        for (int i = 0; i < AuthService.MAX_FAILED_LOGINS; i++) {
            errors(() -> service.changePassword(2, "wrong-one", "NewPass@2026", "NewPass@2026"));
        }
        assertNotNull(seller.getLockedUntil());
        BusinessException e = assertThrows(BusinessException.class,
                () -> service.changePassword(2, PASSWORD, "NewPass@2026", "NewPass@2026"));
        assertEquals("error.locked", e.getMessageKey());
        assertEquals(HASH, seller.getPasswordHash());
    }
}
