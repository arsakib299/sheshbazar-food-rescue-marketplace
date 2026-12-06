package com.sheshbazar.service;

import com.sheshbazar.model.Notification;
import com.sheshbazar.repository.PushRepository;
import com.sheshbazar.repository.PushRepository.Subscription;
import com.sheshbazar.repository.SettingsRepository;
import com.sheshbazar.service.notification.WebPush;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.interfaces.ECPrivateKey;
import java.security.interfaces.ECPublicKey;
import java.text.MessageFormat;
import java.time.Clock;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.MissingResourceException;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Phone and browser notifications (Web Push). Every in-app notification is also pushed to the user's devices that
 * turned notifications on, in the language the device was registered in. The VAPID key pair is created on first
 * start and kept in the settings table (VAPID_PUBLIC_KEY / VAPID_PRIVATE_KEY environment variables win if set).
 * Pushes go out in the background a moment after the notification is saved, so a page never waits for a push
 * service. Only the known browser push services are contacted (the server never posts to arbitrary addresses).
 */
public class PushService {
    private static final Logger LOG = Logger.getLogger(PushService.class.getName());
    static final String PUBLIC_KEY = "push.vapid.public";
    static final String PRIVATE_KEY = "push.vapid.private";
    /** Push services of Chrome/Edge/Android (FCM), Firefox, Safari/iOS and Windows. */
    static final List<String> PUSH_HOSTS = List.of("fcm.googleapis.com", "push.services.mozilla.com",
            "push.apple.com", "notify.windows.com");
    private static final Set<String> LANGS = Set.of("en", "bn");

    private final PushRepository subscriptions;
    private final String subject;
    private final Clock clock;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final ScheduledExecutorService background = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "sheshbazar-push");
        t.setDaemon(true);
        return t;
    });
    private ECPublicKey vapidPublic;
    private ECPrivateKey vapidPrivate;
    private String publicKeyText = "";

    public PushService(PushRepository subscriptions, String subject, Clock clock) {
        this.subscriptions = subscriptions;
        this.subject = subject;
        this.clock = clock;
    }

    /** Loads (or creates once) the VAPID keys. Push stays off if this fails; the site works without it. */
    public void init(SettingsRepository settings, String envPublic, String envPrivate) {
        try {
            String pub = blankToNull(envPublic);
            String priv = blankToNull(envPrivate);
            if (pub == null || priv == null) {
                pub = settings.get(PUBLIC_KEY).orElse(null);
                priv = settings.get(PRIVATE_KEY).orElse(null);
            }
            if (pub == null || priv == null) {
                KeyPair kp = WebPush.newKeyPair();
                pub = WebPush.b64(WebPush.rawPublic((ECPublicKey) kp.getPublic()));
                priv = WebPush.b64(WebPush.rawPrivate((ECPrivateKey) kp.getPrivate()));
                settings.put(PRIVATE_KEY, priv);
                settings.put(PUBLIC_KEY, pub);
                LOG.info("Created the Web Push (VAPID) key pair");
            }
            vapidPublic = WebPush.publicKey(WebPush.unb64(pub));
            vapidPrivate = WebPush.privateKey(WebPush.unb64(priv));
            publicKeyText = pub;
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Web Push is off: the VAPID keys could not be loaded", e);
            vapidPublic = null;
            vapidPrivate = null;
            publicKeyText = "";
        }
    }

    public boolean isEnabled() {
        return vapidPrivate != null;
    }

    /** The application server key browsers need to subscribe (base64url), or "" when push is off. */
    public String publicKey() {
        return publicKeyText;
    }

    /** Saves a device; returns false when the subscription is not acceptable. */
    public boolean subscribe(long userId, String endpoint, String p256dh, String auth, String lang) {
        if (!isEnabled() || !validEndpoint(endpoint)) {
            return false;
        }
        try {
            if (WebPush.unb64(auth).length != 16) {
                return false;
            }
            WebPush.publicKey(WebPush.unb64(p256dh));
        } catch (IllegalArgumentException e) {
            return false;
        }
        subscriptions.save(userId, endpoint.trim(), p256dh.trim(), auth.trim(),
                LANGS.contains(lang) ? lang : "en", clock.instant());
        return true;
    }

    public void unsubscribe(long userId, String endpoint) {
        if (endpoint != null) {
            subscriptions.delete(userId, endpoint.trim());
        }
    }

    /** How many phones or browsers of this user have notifications on. */
    public long deviceCount(long userId) {
        return subscriptions.countForUser(userId);
    }

    public boolean hasDevice(long userId) {
        return subscriptions.countForUser(userId) > 0;
    }

    static boolean validEndpoint(String endpoint) {
        if (endpoint == null || endpoint.length() > 500) {
            return false;
        }
        try {
            URI u = URI.create(endpoint.trim());
            String host = u.getHost() == null ? "" : u.getHost().toLowerCase(Locale.ROOT);
            return "https".equals(u.getScheme()) && u.getPort() == -1 && u.getUserInfo() == null
                    && PUSH_HOSTS.stream().anyMatch(h -> host.equals(h) || host.endsWith("." + h));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    /** Pushes an in-app notification (message key + args) to the user's devices, after a short delay. */
    public void notify(long userId, String messageKey, String link, Object... args) {
        if (!isEnabled()) {
            return;
        }
        String joined = args.length == 0 ? null : Notification.joinArgs(args);
        background.schedule(() -> deliver(userId, messageKey, link, joined), 2, TimeUnit.SECONDS);
    }

    private void deliver(long userId, String messageKey, String link, String joinedArgs) {
        try {
            for (Subscription s : subscriptions.forUser(userId)) {
                send(s, payload(s.lang(), messageKey, link, joinedArgs));
            }
        } catch (RuntimeException e) {
            LOG.log(Level.WARNING, "Push for user " + userId + " failed", e);
        }
    }

    /** The JSON the service worker shows: title, body and the page to open (relative). */
    static String payload(String lang, String messageKey, String link, String joinedArgs) {
        Locale locale = "bn".equals(lang) ? Locale.forLanguageTag("bn") : Locale.ENGLISH;
        ResourceBundle b = ResourceBundle.getBundle("messages", locale);
        String body;
        try {
            Object[] args = joinedArgs == null ? new Object[0]
                    : (Object[]) joinedArgs.split(Notification.ARG_SEPARATOR, -1);
            body = new MessageFormat(b.getString(messageKey), locale).format(args);
        } catch (MissingResourceException | IllegalArgumentException e) {
            body = "bn".equals(lang) ? "নতুন বার্তা" : "You have a new notification";
        }
        String title = "bn".equals(lang) ? "শেষবাজার" : "SheshBazar";
        String url = link == null || !link.startsWith("/") || link.startsWith("//") ? "/account/notifications" : link;
        return "{\"title\":\"" + json(title) + "\",\"body\":\"" + json(body) + "\",\"url\":\"" + json(url) + "\"}";
    }

    private void send(Subscription s, String payload) {
        try {
            WebPush.Request r = WebPush.build(s.endpoint(), WebPush.unb64(s.p256dh()), WebPush.unb64(s.auth()),
                    payload.getBytes(StandardCharsets.UTF_8), vapidPublic, vapidPrivate, subject,
                    clock.instant().plus(Duration.ofHours(12)).getEpochSecond());
            HttpRequest req = HttpRequest.newBuilder(URI.create(s.endpoint()))
                    .timeout(Duration.ofSeconds(15))
                    .header("Content-Encoding", "aes128gcm")
                    .header("Content-Type", "application/octet-stream")
                    .header("TTL", "86400")
                    .header("Urgency", "normal")
                    .header("Authorization", r.authorization())
                    .POST(HttpRequest.BodyPublishers.ofByteArray(r.body()))
                    .build();
            int status = http.send(req, HttpResponse.BodyHandlers.discarding()).statusCode();
            if (status == 404 || status == 410) {
                subscriptions.deleteEndpoint(s.endpoint()); // the device unsubscribed or the browser was reset
            } else if (status >= 300) {
                LOG.warning("Push service answered " + status + " for subscription " + s.id());
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (Exception e) {
            LOG.log(Level.WARNING, "Push to subscription " + s.id() + " failed", e);
        }
    }

    private static String json(String s) {
        StringBuilder b = new StringBuilder();
        for (char c : s.toCharArray()) {
            switch (c) {
                case '"' -> b.append("\\\"");
                case '\\' -> b.append("\\\\");
                case '\n' -> b.append("\\n");
                default -> {
                    if (c < 0x20) {
                        b.append(String.format(Locale.ROOT, "\\u%04x", (int) c));
                    } else {
                        b.append(c);
                    }
                }
            }
        }
        return b.toString();
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    public void close() {
        background.shutdown();
    }
}
