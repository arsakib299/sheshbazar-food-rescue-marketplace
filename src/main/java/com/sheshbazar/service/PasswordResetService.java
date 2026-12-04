package com.sheshbazar.service;

import com.sheshbazar.exception.ValidationException;
import com.sheshbazar.model.Role;
import com.sheshbazar.model.User;
import com.sheshbazar.repository.UserRepository;
import com.sheshbazar.service.notification.EmailSender;
import com.sheshbazar.service.notification.Notifier;
import com.sheshbazar.util.FormValidator;
import com.sheshbazar.util.PasswordHasher;

import java.time.Clock;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.logging.Logger;

/**
 * "Forgot password": a one-time code is e-mailed to the account's address, and the code plus a new password sets
 * the password. The answers never reveal whether an e-mail address or mobile number has an account. A successful
 * reset also unlocks the account and marks the e-mail verified (the person proved they read that inbox).
 * Customers and sellers only: an admin password is never reset by e-mail, which keeps the admin account out of
 * reach of anyone who gets into a mailbox.
 */
public class PasswordResetService {
    private static final Logger LOG = Logger.getLogger(PasswordResetService.class.getName());

    private final UserRepository users;
    private final EmailSender email;
    private final Notifier notifier;
    private final OneTimeCodes codes;

    public PasswordResetService(UserRepository users, EmailSender email, Notifier notifier, Clock clock) {
        this.users = users;
        this.email = email;
        this.notifier = notifier;
        this.codes = new OneTimeCodes(Duration.ofMinutes(10), 5, Duration.ofSeconds(60), clock);
    }

    /** Without an e-mail provider a reset code cannot reach anyone, so the page says to contact the admin. */
    public boolean isAvailable() {
        return email.isEnabled();
    }

    public long codeMinutes() {
        return codes.validity().toMinutes();
    }

    /** E-mails a code when the e-mail address or mobile number belongs to an active account; silent otherwise. */
    public void requestCode(String identifier, Locale locale) {
        Optional<User> user = find(identifier);
        if (user.isEmpty() || !user.get().isActive() || !isAvailable()) {
            return;
        }
        String code = codes.issue(user.get().getId());
        if (code == null) {
            return; // asked again within a minute: the earlier code is still on its way
        }
        String[] m = CodeEmail.build("mail.reset", code, codeMinutes(), locale);
        if (!email.send(user.get().getEmail(), m[0], m[1], m[2])) {
            LOG.warning("Password reset e-mail was not sent for user " + user.get().getId());
        }
    }

    /** Sets the new password when the code is right; returns the account (for the right login page). */
    public User reset(String identifier, String code, String newPassword, String confirm) {
        FormValidator v = new FormValidator();
        if (code == null || !code.trim().matches("\\d{6}")) {
            v.reject("code", "forgot.codeWrong");
        }
        String password = v.password("newPassword", newPassword, confirm);
        v.throwIfInvalid();
        User user = find(identifier).filter(User::isActive).orElse(null);
        if (user == null || !codes.verify(user.getId(), code)) {
            throw new ValidationException(Map.of("code", "forgot.codeWrong"));
        }
        users.updatePassword(user.getId(), PasswordHasher.hash(password));
        if (!user.isEmailVerified()) {
            users.markEmailVerified(user.getId());
        }
        notifier.send(user.getId(), "notify.passwordChanged", user.getHomePath());
        return user;
    }

    private Optional<User> find(String identifier) {
        String id = identifier == null ? "" : identifier.trim();
        if (id.isEmpty()) {
            return Optional.empty();
        }
        // Same normalisation as the login form: e-mail in lower case, mobile number in its standard form.
        id = id.contains("@") ? id.toLowerCase(Locale.ROOT) : FormValidator.normalizeMobile(id);
        return users.findByLogin(id).filter(u -> u.getRole() != Role.ADMIN);
    }
}
