package com.sheshbazar.service;

import com.sheshbazar.exception.NotFoundException;
import com.sheshbazar.model.Shop;
import com.sheshbazar.repository.FavouriteRepository;
import com.sheshbazar.repository.FavouriteRepository.Follower;
import com.sheshbazar.service.notification.EmailSender;
import com.sheshbazar.service.notification.Notifier;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.LongFunction;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Favourite shops and new-deal alerts. When a saved shop lists a new deal, its followers get an in-app notification
 * and, unless they turned it off, an e-mail; at most one alert per shop every {@link #ALERT_GAP}, so a shop listing
 * several deals at once does not flood anyone. Alerts are sent in the background.
 */
public class FavouriteService {
    private static final Logger LOG = Logger.getLogger(FavouriteService.class.getName());
    static final Duration ALERT_GAP = Duration.ofHours(6);

    private final FavouriteRepository favourites;
    private final ShopService shopService;
    private final Notifier notifier;
    private final EmailSender email;
    private final Clock clock;
    private final ExecutorService background = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "sheshbazar-deal-alerts");
        t.setDaemon(true);
        return t;
    });

    public FavouriteService(FavouriteRepository favourites, ShopService shopService, Notifier notifier,
                            EmailSender email, Clock clock) {
        this.favourites = favourites;
        this.shopService = shopService;
        this.notifier = notifier;
        this.email = email;
        this.clock = clock;
    }

    /** Saves or unsaves a verified shop; returns true when it is now a favourite. */
    public boolean toggle(long customerId, long shopId) {
        Shop shop = shopService.shopById(shopId);
        if (!shop.isVerified()) {
            throw new NotFoundException();
        }
        if (favourites.isFavourite(customerId, shopId)) {
            favourites.remove(customerId, shopId);
            return false;
        }
        favourites.add(customerId, shopId, clock.instant());
        return true;
    }

    public boolean isFavourite(long customerId, long shopId) {
        return favourites.isFavourite(customerId, shopId);
    }

    /** The customer's saved shops that are still verified, newest first. */
    public List<Shop> favouriteShops(long customerId) {
        List<Shop> shops = new ArrayList<>();
        for (long id : favourites.shopIds(customerId)) {
            try {
                Shop s = shopService.shopById(id);
                if (s.isVerified()) {
                    shops.add(s);
                }
            } catch (NotFoundException ignored) {
                // shop removed
            }
        }
        return shops;
    }

    public boolean emailsOn(long customerId) {
        return favourites.emailsOn(customerId);
    }

    public void setEmailsOn(long customerId, boolean on) {
        favourites.setEmailsOn(customerId, on, clock.instant());
    }

    /**
     * A seller listed a new deal: alert the shop's followers (in the background).
     * @param dealPath       site-relative link to the deal, e.g. /listing?id=7
     * @param unsubscribeUrl builds the "stop these e-mails" link for a customer id (a signed link)
     */
    public void newDeal(long shopId, String shopName, String dealTitle, String dealPath, String siteBase,
                        LongFunction<String> unsubscribeUrl) {
        background.execute(() -> {
            try {
                alert(shopId, shopName, dealTitle, dealPath, siteBase, unsubscribeUrl);
            } catch (RuntimeException e) {
                LOG.log(Level.WARNING, "New-deal alerts for shop " + shopId + " failed", e);
            }
        });
    }

    void alert(long shopId, String shopName, String dealTitle, String dealPath, String siteBase,
               LongFunction<String> unsubscribeUrl) {
        Instant now = clock.instant();
        String dealUrl = siteBase + dealPath;
        String favouritesUrl = siteBase + "/customer/account#favourites";
        for (Follower f : favourites.followers(shopId)) {
            if (!due(f.lastNotifiedAt(), now)) {
                continue;
            }
            notifier.send(f.customerId(), "notify.favouriteDeal", dealPath, shopName, dealTitle);
            if (f.emailsOn() && email.isEnabled() && f.email() != null) {
                String[] m = dealMail(shopName, dealTitle, dealUrl, favouritesUrl, unsubscribeUrl.apply(f.customerId()));
                if (!email.send(f.email(), m[0], m[1], m[2])) {
                    LOG.warning("New-deal e-mail to customer " + f.customerId() + " was not sent");
                }
            }
            favourites.markNotified(f.customerId(), shopId, now);
        }
    }

    /** True when the follower has not been alerted about this shop within the gap. */
    static boolean due(Instant lastNotifiedAt, Instant now) {
        return lastNotifiedAt == null || !now.isBefore(lastNotifiedAt.plus(ALERT_GAP));
    }

    /** Subject, text and HTML of the new-deal e-mail, in English and Bangla (no network; unit-tested). */
    static String[] dealMail(String shopName, String dealTitle, String dealUrl, String favouritesUrl, String unsubscribeUrl) {
        String subject = "New deal at " + shopName + " | " + shopName + "-এ নতুন ডিল";
        String text = shopName + " just listed a new deal: " + dealTitle + "\n"
                + shopName + "-এ নতুন ডিল এসেছে: " + dealTitle + "\n\n"
                + dealUrl + "\n\n"
                + "You get this because you saved " + shopName + " as a favourite. Manage favourites: " + favouritesUrl + "\n"
                + "Stop these e-mails / এমন ইমেইল বন্ধ করুন: " + unsubscribeUrl + "\n";
        String html = "<div style=\"font-family:Arial,sans-serif;max-width:520px;margin:auto;color:#1f2937\">"
                + "<h2 style=\"color:#1b6f41;margin:0 0 12px\">SheshBazar</h2>"
                + "<p style=\"font-size:16px;margin:0 0 4px\"><strong>" + esc(shopName) + "</strong> just listed a new deal:</p>"
                + "<p style=\"font-size:16px;margin:0 0 16px\"><strong>" + esc(shopName) + "</strong>-এ নতুন ডিল এসেছে:</p>"
                + "<p style=\"font-size:22px;font-weight:bold;margin:0 0 20px\">" + esc(dealTitle) + "</p>"
                + "<p style=\"margin:0 0 24px\"><a href=\"" + esc(dealUrl) + "\" style=\"background:#1b6f41;color:#fff;padding:10px 18px;"
                + "border-radius:8px;text-decoration:none;font-weight:bold\">See the deal / ডিলটি দেখুন</a></p>"
                + "<p style=\"color:#6b7280;font-size:12px;margin:0\">You get this because you saved " + esc(shopName)
                + " as a favourite. <a href=\"" + esc(favouritesUrl) + "\" style=\"color:#6b7280\">Manage favourites</a> · "
                + "<a href=\"" + esc(unsubscribeUrl) + "\" style=\"color:#6b7280\">Stop these e-mails / এমন ইমেইল বন্ধ করুন</a></p></div>";
        return new String[] {subject, text, html};
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
