package com.sheshbazar.service;

import com.sheshbazar.config.TransactionManager;
import com.sheshbazar.exception.BusinessException;
import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.User;
import com.sheshbazar.repository.UserRepository;
import com.sheshbazar.service.notification.Notifier;
import com.sheshbazar.util.FormValidator;
import com.sheshbazar.util.PasswordHasher;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;

/** Self-service account changes: name, mobile number and password. */
public class AccountService {
    private final UserRepository users;
    private final Notifier notifier;
    private final TransactionManager tx;
    private final Clock clock;

    public AccountService(UserRepository users, Notifier notifier, TransactionManager tx, Clock clock) {
        this.users = users;
        this.notifier = notifier;
        this.tx = tx;
        this.clock = clock;
    }

    /** Outcome of a profile update, so the caller can refresh the session and prompt for OTP. */
    public record ProfileChange(User user, boolean mobileChanged) {
    }

    /**
     * Updates the full name and mobile number. A new mobile number must be unique and is marked unverified,
     * so the seller is asked to confirm it with a one-time code again.
     */
    public ProfileChange updateProfile(long userId, Map<String, String> form) {
        return tx.inTransaction(() -> {
            User user = users.findById(userId).orElseThrow(NotFoundException::new);
            FormValidator v = new FormValidator();
            String name = v.required("fullName", form.get("fullName"), 100);
            if (!name.isEmpty() && name.length() < 2) {
                v.reject("fullName", "validation.nameShort");
            }
            String mobile = v.mobile("mobile", form.get("mobile"));
            boolean changed = !mobile.equals(user.getMobile());
            if (!v.hasErrors() && changed && users.existsByMobile(mobile)) {
                v.reject("mobile", "validation.mobileTaken");
            }
            v.throwIfInvalid();
            boolean verified = user.isMobileVerified() && !changed;
            users.updateProfile(userId, name, mobile, verified);
            user.setFullName(name);
            user.setMobile(mobile);
            user.setMobileVerified(verified);
            if (changed) {
                notifier.send(userId, "notify.profileUpdated", user.getHomePath());
            }
            return new ProfileChange(user, changed);
        });
    }

    /**
     * Changes the password after checking the current one. Wrong current passwords count towards the same
     * five-attempt lock as the login form, so a stolen session cannot be used to guess the password.
     */
    public void changePassword(long userId, String current, String next, String confirm) {
        User user = users.findById(userId).orElseThrow(NotFoundException::new);
        Instant now = clock.instant();
        if (user.isLockedAt(now)) {
            long minutes = Math.max(1, Duration.between(now, user.getLockedUntil()).toMinutes());
            throw new BusinessException("error.locked", minutes);
        }
        FormValidator v = new FormValidator();
        if (current == null || current.isEmpty()) {
            v.reject("currentPassword", "validation.required");
        }
        String password = v.password("newPassword", next, confirm);
        if (v.hasErrors()) {
            v.throwIfInvalid();
        }
        if (!PasswordHasher.verify(current, user.getPasswordHash())) {
            user.registerFailedLogin(now, AuthService.MAX_FAILED_LOGINS, AuthService.LOCK_DURATION);
            users.updateLoginState(user);
            throw new ValidationException(Map.of("currentPassword", "validation.currentPassword"));
        }
        if (PasswordHasher.verify(password, user.getPasswordHash())) {
            throw new ValidationException(Map.of("newPassword", "validation.passwordSame"));
        }
        tx.run(() -> {
            users.updatePassword(userId, PasswordHasher.hash(password));
            notifier.send(userId, "notify.passwordChanged", user.getHomePath());
        });
    }
}
