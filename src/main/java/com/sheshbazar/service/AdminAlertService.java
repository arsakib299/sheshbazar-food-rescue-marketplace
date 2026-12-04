package com.sheshbazar.service;

import com.sheshbazar.model.Seller;
import com.sheshbazar.model.Shop;
import com.sheshbazar.service.notification.EmailSender;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

/**
 * E-mails the platform admin when something needs a decision: a new seller who has verified their e-mail and can be
 * approved. Sent in the background so the seller is never kept waiting by the mail provider; the in-app notification
 * to the admins is unchanged, so nothing is lost if the e-mail fails.
 */
public class AdminAlertService {
    private static final Logger LOG = Logger.getLogger(AdminAlertService.class.getName());

    private final EmailSender email;
    private final String adminEmail;
    private final ExecutorService background = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "sheshbazar-admin-mail");
        t.setDaemon(true);
        return t;
    });

    public AdminAlertService(EmailSender email, String adminEmail) {
        this.email = email;
        this.adminEmail = adminEmail == null ? "" : adminEmail.trim();
    }

    public boolean isEnabled() {
        return email.isEnabled() && !adminEmail.isEmpty();
    }

    /**
     * A new seller has verified their e-mail, so the admin can approve now.
     * @param approveUrl signed link to the approval page (it shows the details and still asks for a button press)
     * @param reviewUrl  link to the seller's page in the admin panel (needs the admin login)
     */
    public void sellerReadyForApproval(Seller seller, String approveUrl, String reviewUrl) {
        if (!isEnabled()) {
            return;
        }
        String[] mail = newSellerMail(seller, approveUrl, reviewUrl);
        background.execute(() -> {
            if (!email.send(adminEmail, mail[0], mail[1], mail[2])) {
                LOG.warning("New-seller e-mail to the admin was not sent (the in-app notification still is)");
            }
        });
    }

    /** Subject, plain text and HTML of the new-seller e-mail (no network; unit-tested). */
    static String[] newSellerMail(Seller seller, String approveUrl, String reviewUrl) {
        Shop shop = seller.getShop();
        String category = label(shop.getCategory() == null ? "" : shop.getCategory().name());
        String place = join(shop.getArea(), shop.getDistrict());
        String subject = "New seller ready for approval: " + shop.getName();
        String text = "A new shop has registered on SheshBazar, verified its e-mail address and is waiting for your"
                + " approval.\n\n"
                + "Shop: " + shop.getName() + "\n"
                + "Category: " + category + "\n"
                + "Address: " + shop.getAddress() + "\n"
                + "Area: " + place + "\n"
                + "Owner: " + seller.getFullName() + "\n"
                + "E-mail: " + seller.getEmail() + "\n"
                + "Mobile: " + seller.getMobile() + "\n\n"
                + "Approve (shows the details and asks you to confirm; works for 7 days): " + approveUrl + "\n"
                + "Admin panel (to reject or ask for more details): " + reviewUrl + "\n";
        String html = "<div style=\"font-family:Arial,sans-serif;max-width:520px;margin:auto;color:#1f2937\">"
                + "<h2 style=\"color:#1b6f41;margin:0 0 12px\">SheshBazar</h2>"
                + "<p>A new shop has registered, verified its e-mail address and is waiting for your approval.</p>"
                + "<table style=\"border-collapse:collapse;font-size:15px\">"
                + row("Shop", shop.getName()) + row("Category", category) + row("Address", shop.getAddress())
                + row("Area", place) + row("Owner", seller.getFullName()) + row("E-mail", seller.getEmail())
                + row("Mobile", seller.getMobile())
                + "</table>"
                + "<p style=\"margin-top:20px\"><a href=\"" + escape(approveUrl) + "\" style=\"background:#1b6f41;"
                + "color:#fff;padding:10px 18px;border-radius:8px;text-decoration:none;font-weight:bold\">Approve seller</a>"
                + " &nbsp; <a href=\"" + escape(reviewUrl) + "\" style=\"color:#1b6f41\">Open in the admin panel</a></p>"
                + "<p style=\"color:#6b7280;font-size:13px\">The approve page shows these details again and asks you to"
                + " confirm. The link works for 7 days. To reject or ask for more details, use the admin panel.</p></div>";
        return new String[] {subject, text, html};
    }

    private static String row(String label, String value) {
        return "<tr><td style=\"padding:4px 12px 4px 0;color:#6b7280\">" + label
                + "</td><td style=\"padding:4px 0\"><strong>" + escape(value) + "</strong></td></tr>";
    }

    private static String label(String enumName) {
        if (enumName.isEmpty()) {
            return "";
        }
        String s = enumName.replace('_', ' ').toLowerCase(Locale.ROOT);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    private static String join(String a, String b) {
        boolean hasA = a != null && !a.isBlank();
        boolean hasB = b != null && !b.isBlank();
        return hasA && hasB ? a + ", " + b : hasA ? a : hasB ? b : "";
    }

    private static String escape(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;");
    }
}
