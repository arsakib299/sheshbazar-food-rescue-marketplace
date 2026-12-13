package com.sheshbazar.service;

import com.sheshbazar.model.DietaryTag;
import com.sheshbazar.model.DietaryTags;
import com.sheshbazar.model.Donation;
import com.sheshbazar.model.Ngo;
import com.sheshbazar.service.notification.EmailSender;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.BiFunction;
import java.util.logging.Logger;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * E-mails to partner organisations, in the language the seller chose: a new offer (with the link to answer it), the pickup code
 * after they accept, and a cancellation. Sent in the background. Addresses ending in .test are never e-mailed.
 */
public class DonationMailer {
    private static final Logger LOG = Logger.getLogger(DonationMailer.class.getName());

    private final EmailSender email;
    private final BiFunction<Donation, Donation.Offer, String> link;
    private final ExecutorService background = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "sheshbazar-donation-mail");
        t.setDaemon(true);
        return t;
    });

    /** @param link one partner's signed page for one donation */
    public DonationMailer(EmailSender email, BiFunction<Donation, Donation.Offer, String> link) {
        this.email = email;
        this.link = link;
    }

    /** True when the partners really get an e-mail about this donation. */
    public boolean reaches(Donation d) {
        return d.getOffers().stream().anyMatch(o -> reaches(o.ngo()));
    }

    public boolean reaches(Ngo ngo) {
        return email.isEnabled() && ngo.isReachable();
    }

    /** Only to the organisation whose turn it is. */
    public void offered(Donation d, Donation.Offer o) {
        send(d, o, "offer");
    }

    /**
     * Opens WhatsApp with a ready message to this organisation, for when its e-mail is slow. The seller presses Send.
     * Null for numbers that are only examples. The pickup code is never in the message: the organisation shows it.
     */
    public String whatsapp(Donation d, Donation.Offer o) {
        if (!o.ngo().isReachable()) {
            return null;
        }
        return "https://wa.me/88" + o.ngo().mobile() + "?text="
                + URLEncoder.encode(whatsappText(d, o.ngo(), link.apply(d, o)), StandardCharsets.UTF_8).replace("+", "%20");
    }

    static String whatsappText(Donation d, Ngo to, String link) {
        Locale locale = Locale.forLanguageTag(d.getLang());
        ResourceBundle b = ResourceBundle.getBundle("messages", locale);
        String shop = d.getShop().getName();
        String items = d.getQuantity() + " x " + d.getTitle();
        boolean accepted = d.getNgo() != null;
        return MessageFormat.format(b.getString("mail.donation.hello"), to.contact()) + "\n\n"
                + MessageFormat.format(b.getString(accepted ? "whatsapp.donation.reminder" : "whatsapp.donation.offer"), shop, items) + "\n\n"
                + b.getString("mail.donation.collectBy") + ": " + MailLayout.when(d.getCollectBy(), locale) + "\n"
                + b.getString("mail.donation.where") + ": " + shop + ", " + d.getShop().getAddress() + ", " + d.getShop().getArea() + "\n\n"
                + b.getString(accepted ? "whatsapp.donation.view" : "whatsapp.donation.answer") + ":\n" + link;
    }

    public void accepted(Donation d) {
        send(d, "accepted");
    }

    public void cancelled(Donation d) {
        send(d, "cancelled");
    }

    private void send(Donation d, Donation.Offer o, String kind) {
        if (!reaches(o.ngo())) {
            return;
        }
        String[] mail = mail(d, o.ngo(), kind, link.apply(d, o));
        background.execute(() -> {
            if (!email.send(o.ngo().email(), mail[0], mail[1], mail[2])) {
                LOG.warning("Donation " + d.getId() + ": the '" + kind + "' e-mail to partner " + o.ngo().id() + " was not sent");
            }
        });
    }

    private void send(Donation d, String kind) {
        for (Donation.Offer o : d.getOffers()) {
            // Once one organisation has accepted, only that one hears more; those who declined hear nothing more.
            if (d.getNgo() == null ? o.isWaiting() && o.sent() : o.ngo().id() == d.getNgo().id()) {
                send(d, o, kind);
            }
        }
    }

    /** Subject, text and HTML (no network; unit-tested). Only the "accepted" mail contains the pickup code. */
    static String[] mail(Donation d, Ngo to, String kind, String link) {
        Locale locale = Locale.forLanguageTag(d.getLang());
        ResourceBundle b = ResourceBundle.getBundle("messages", locale);
        String shop = d.getShop().getName();
        String items = d.getQuantity() + " x " + d.getTitle();
        String subject = MessageFormat.format(b.getString("mail.donation." + kind + ".subject"), shop, items);
        String hello = MessageFormat.format(b.getString("mail.donation.hello"), to.contact());
        String intro = MessageFormat.format(b.getString("mail.donation." + kind + ".intro"), shop, items);
        boolean accepted = "accepted".equals(kind);

        StringBuilder text = new StringBuilder(hello).append("\n\n").append(intro).append("\n\n");
        StringBuilder html = new StringBuilder(MailLayout.open(b.getString("mail.donation." + kind + ".title")))
                .append(MailLayout.p(hello)).append(MailLayout.p(intro));
        if (accepted) {
            text.append(b.getString("mail.donation.code")).append(": ").append(d.getPickupCode()).append("\n");
            html.append(MailLayout.code(b.getString("mail.donation.code"), d.getPickupCode()));
        }
        if (!"cancelled".equals(kind)) {
            html.append(MailLayout.tableOpen());
            row(text, html, b.getString("mail.donation.food"), items);
            if (d.getExpiryAt() != null) {
                row(text, html, b.getString("mail.donation.expiry"), MailLayout.when(d.getExpiryAt(), locale));
            }
            if (d.isFood()) {
                row(text, html, b.getString("mail.donation.allergens"), allergens(d, b));
            }
            row(text, html, b.getString("mail.donation.collectBy"), MailLayout.when(d.getCollectBy(), locale));
            if (!accepted) {
                row(text, html, b.getString("mail.donation.answerBy"), MailLayout.when(d.getRespondBy(), locale));
            }
            row(text, html, b.getString("mail.donation.where"),
                    shop + ", " + d.getShop().getAddress() + ", " + d.getShop().getArea());
            if (accepted) {
                row(text, html, b.getString("mail.donation.phone"), d.getSellerMobile());
            }
            if (d.getNote() != null) {
                row(text, html, b.getString("mail.donation.note"), d.getNote());
            }
            html.append("</table>");
            String button = b.getString("mail.donation." + kind + ".button");
            String site = MailLayout.siteOf(link, "/donation?");
            text.append("\n").append(button).append(":\n").append(link).append("\n");
            html.append(MailLayout.buttons(MailLayout.button(link, button, true)));
            if (site != null && d.getShop().getLocation() != null) {
                String directions = MailLayout.directions(site, d.getShopId());
                text.append("\n").append(b.getString("mail.directions")).append(":\n").append(directions).append("\n");
                html.append(MailLayout.map(site, d.getShopId(), MessageFormat.format(b.getString("mail.mapAlt"), shop)))
                        .append(MailLayout.buttons(MailLayout.button(directions, b.getString("mail.directions"), false)));
            }
        }
        if (accepted) {
            text.append("\n").append(b.getString("mail.donation.check")).append("\n");
            html.append(MailLayout.p(b.getString("mail.donation.check")));
        }
        text.append("\n").append(b.getString("mail.regards")).append("\n\n").append(b.getString("mail.donation.why")).append("\n");
        html.append(MailLayout.p(b.getString("mail.regards"))).append(MailLayout.close(MailLayout.esc(b.getString("mail.donation.why"))));
        return new String[] {subject, text.toString(), html.toString()};
    }

    /** What the shop stated, or a clear note that it said nothing (never silence, which could be read as "none"). */
    private static String allergens(Donation d, ResourceBundle b) {
        if (d.getDietaryTags().has(DietaryTag.NO_ALLERGENS)) {
            return b.getString("mail.donation.allergensNone");
        }
        String known = Stream.concat(DietaryTags.ALLERGENS.stream().filter(d.getDietaryTags()::has).map(t -> b.getString(t.getKey())),
                d.getDietaryTags().getOwn().stream()).collect(Collectors.joining(", "));
        return known.isEmpty() ? b.getString("mail.donation.allergensUnknown") : known;
    }

    private static void row(StringBuilder text, StringBuilder html, String label, String value) {
        text.append(label).append(": ").append(value).append("\n");
        html.append(MailLayout.row(label, value));
    }
}
