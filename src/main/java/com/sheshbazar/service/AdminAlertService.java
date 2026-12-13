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
        String html = MailLayout.open("New seller ready for approval")
                + MailLayout.p("A new shop has registered, verified its e-mail address and is waiting for your approval.")
                + MailLayout.tableOpen()
                + MailLayout.row("Shop", shop.getName()) + MailLayout.row("Category", category)
                + MailLayout.row("Address", shop.getAddress()) + MailLayout.row("Area", place)
                + MailLayout.row("Owner", seller.getFullName()) + MailLayout.row("E-mail", seller.getEmail())
                + MailLayout.row("Mobile", seller.getMobile())
                + "</table>"
                + MailLayout.buttons(MailLayout.button(approveUrl, "Approve seller", true),
                        MailLayout.button(reviewUrl, "Open in the admin panel", false))
                + MailLayout.small("The approval page shows these details again and asks you to confirm. The link works for"
                        + " 7 days. To reject the shop or ask for more details, use the admin panel.")
                + MailLayout.close("You receive this e-mail as the SheshBazar administrator.");
        return new String[] {subject, text, html};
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
}
