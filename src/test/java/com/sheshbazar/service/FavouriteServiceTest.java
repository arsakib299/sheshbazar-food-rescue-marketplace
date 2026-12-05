package com.sheshbazar.service;

import com.sheshbazar.repository.FavouriteRepository;
import com.sheshbazar.service.notification.EmailSender;
import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FavouriteServiceTest {
    private static final Instant NOW = Instant.parse("2026-12-05T12:00:00Z");

    /** In-memory followers of shop 5. */
    private static final class FakeRepo implements FavouriteRepository {
        final List<Follower> followers = new ArrayList<>();
        final Map<Long, Instant> notified = new HashMap<>();
        @Override public boolean isFavourite(long c, long s) { return false; }
        @Override public void add(long c, long s, Instant at) { }
        @Override public void remove(long c, long s) { }
        @Override public List<Long> shopIds(long c) { return List.of(); }
        @Override public List<Follower> followers(long shopId) { return followers; }
        @Override public void markNotified(long c, long s, Instant at) { notified.put(c, at); }
        @Override public boolean emailsOn(long c) { return true; }
        @Override public void setEmailsOn(long c, boolean on, Instant at) { }
    }

    @Test
    void followersHearOnceEveryFewHoursAndOptedOutOnesGetNoEmail() {
        FakeRepo repo = new FakeRepo();
        repo.followers.add(new FavouriteRepository.Follower(1, "a@example.com", true, null));
        repo.followers.add(new FavouriteRepository.Follower(2, "b@example.com", false, null));          // e-mails off
        repo.followers.add(new FavouriteRepository.Follower(3, "c@example.com", true, NOW.minus(Duration.ofHours(2))));
        List<String> inApp = new ArrayList<>();
        List<String> mails = new ArrayList<>();
        EmailSender mailer = new EmailSender() {
            @Override public boolean send(String to, String s, String t, String h) { mails.add(to); return true; }
            @Override public boolean isEnabled() { return true; }
        };
        FavouriteService service = new FavouriteService(repo, null,
                (userId, key, link, args) -> inApp.add(userId + " " + link), mailer, Clock.fixed(NOW, ZoneOffset.UTC));

        service.alert(5, "Ruchi Kitchen", "Chicken Roll", "/listing?id=9", "https://x.test", id -> "https://x.test/unsubscribe?t=" + id);

        assertEquals(List.of("1 /listing?id=9", "2 /listing?id=9"), inApp, "customer 3 was alerted 2 hours ago");
        assertEquals(List.of("a@example.com"), mails, "customer 2 turned e-mails off");
        assertEquals(NOW, repo.notified.get(1L));
        assertFalse(repo.notified.containsKey(3L));
    }

    @Test
    void theGapIsSixHours() {
        assertTrue(FavouriteService.due(null, NOW));
        assertFalse(FavouriteService.due(NOW.minus(Duration.ofHours(5)), NOW));
        assertTrue(FavouriteService.due(NOW.minus(Duration.ofHours(6)), NOW));
    }

    @Test
    void mailLinksToTheDealAndCanBeStoppedAndEscapesNames() {
        String[] m = FavouriteService.dealMail("<b>Shop</b>", "Roll & Tea", "https://x.test/listing?id=9",
                "https://x.test/customer/account#favourites", "https://x.test/unsubscribe?t=abc");
        assertTrue(m[0].contains("<b>Shop</b>"), "subject is plain text");
        assertTrue(m[2].contains("&lt;b&gt;Shop&lt;/b&gt;") && !m[2].contains("<b>Shop"));
        assertTrue(m[2].contains("Roll &amp; Tea"));
        for (String part : new String[] {m[1], m[2]}) {
            assertTrue(part.contains("https://x.test/listing?id=9"));
            assertTrue(part.contains("unsubscribe?t=abc"));
        }
    }
}
