package com.sheshbazar.service;

import com.sheshbazar.model.Order;
import com.sheshbazar.model.OrderItem;
import com.sheshbazar.model.PaymentType;
import com.sheshbazar.service.notification.EmailSender;
import com.sheshbazar.util.TimeUtil;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.logging.Logger;

/**
 * E-mails sent when an order is confirmed: the customer gets the pickup code with everything needed to collect
 * (in their language), the seller gets the new order without the code (the customer shows it at pickup). Sent in
 * the background; the in-app notifications are unchanged, so nothing is lost if an e-mail fails.
 */
public class OrderMailer {
    private static final Logger LOG = Logger.getLogger(OrderMailer.class.getName());

    private final EmailSender email;
    private final ExecutorService background = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "sheshbazar-order-mail");
        t.setDaemon(true);
        return t;
    });

    public OrderMailer(EmailSender email) {
        this.email = email;
    }

    public void orderConfirmed(Order order, String customerEmail, Locale customerLocale, String orderUrl,
                               String sellerEmail, String sellerUrl) {
        if (!email.isEnabled()) {
            return;
        }
        String[] toCustomer = customerMail(order, customerLocale, orderUrl);
        String[] toSeller = sellerMail(order, sellerUrl);
        background.execute(() -> {
            if (customerEmail != null && !email.send(customerEmail, toCustomer[0], toCustomer[1], toCustomer[2])) {
                LOG.warning("Order " + order.getId() + ": confirmation e-mail to the customer was not sent");
            }
            if (sellerEmail != null && !email.send(sellerEmail, toSeller[0], toSeller[1], toSeller[2])) {
                LOG.warning("Order " + order.getId() + ": new-order e-mail to the seller was not sent");
            }
        });
    }

    /** Subject, text and HTML for the customer, in their language (no network; unit-tested). */
    static String[] customerMail(Order o, Locale locale, String orderUrl) {
        ResourceBundle b = ResourceBundle.getBundle("messages", locale == null ? Locale.ENGLISH : locale);
        String window = TimeUtil.formatWindow(o.getPickupWindow().getStart(), o.getPickupWindow().getEnd()).replace(" \u2013 ", " - ");
        String payment = b.getString("payment." + o.getPaymentType().name());
        String due = o.getPaymentType() == PaymentType.CASH_ON_PICKUP
                ? MessageFormat.format(b.getString("mail.order.payAtPickup"), o.getTotal().format())
                : b.getString("mail.order.paidOnline");
        String subject = MessageFormat.format(b.getString("mail.order.subject"), String.valueOf(o.getId()), o.getPickupCode());

        StringBuilder text = new StringBuilder();
        text.append(MessageFormat.format(b.getString("mail.order.intro"), o.getShopName())).append("\n\n")
                .append(b.getString("mail.order.code")).append(": ").append(o.getPickupCode()).append("\n")
                .append(b.getString("mail.order.where")).append(": ").append(o.getShopName()).append(", ")
                .append(nz(o.getShopAddress())).append("\n")
                .append(b.getString("mail.order.when")).append(": ").append(window).append("\n\n");
        StringBuilder rows = new StringBuilder();
        for (OrderItem i : o.getItems()) {
            text.append(i.getQuantity()).append(" x ").append(i.getTitle()).append("  ").append(i.getLineTotal().format()).append("\n");
            rows.append("<tr><td style=\"padding:4px 12px 4px 0\">").append(i.getQuantity()).append(" &times; ")
                    .append(esc(i.getTitle())).append("</td><td style=\"padding:4px 0;text-align:right\">")
                    .append(i.getLineTotal().format()).append("</td></tr>");
        }
        String saved = MessageFormat.format(b.getString("mail.order.saved"), o.getSavings().format());
        text.append(b.getString("mail.order.total")).append(": ").append(o.getTotal().format()).append(" (").append(saved).append(")\n")
                .append(payment).append(". ").append(due).append("\n\n")
                .append(b.getString("mail.order.show")).append("\n").append(orderUrl).append("\n");

        String site = MailLayout.siteOf(orderUrl, "/customer/order");
        String directions = site == null ? null : MailLayout.directions(site, o.getShopId());
        if (directions != null) {
            text.append("\n").append(b.getString("mail.directions")).append(":\n").append(directions).append("\n");
        }
        String html = MailLayout.open(b.getString("mail.order.title"))
                + MailLayout.p(MessageFormat.format(b.getString("mail.order.intro"), o.getShopName()))
                + MailLayout.code(b.getString("mail.order.code"), o.getPickupCode())
                + MailLayout.tableOpen()
                + MailLayout.row(b.getString("mail.order.where"), o.getShopName() + ", " + nz(o.getShopAddress()))
                + MailLayout.row(b.getString("mail.order.when"), window)
                + "</table>"
                + "<table role=\"presentation\" style=\"border-collapse:collapse;font-size:15px;width:100%;margin:0 0 12px\">" + rows
                + "<tr><td style=\"padding:8px 12px 4px 0;border-top:1px solid #e3dfd3\"><strong>" + esc(b.getString("mail.order.total"))
                + "</strong></td><td style=\"padding:8px 0 4px;border-top:1px solid #e3dfd3;text-align:right\"><strong>"
                + o.getTotal().format() + "</strong></td></tr></table>"
                + MailLayout.p(payment + ": " + due)
                + MailLayout.p(saved)
                + MailLayout.buttons(MailLayout.button(orderUrl, b.getString("mail.order.open"), true),
                        directions == null ? "" : MailLayout.button(directions, b.getString("mail.directions"), false))
                + (site == null ? "" : MailLayout.map(site, o.getShopId(), MessageFormat.format(b.getString("mail.mapAlt"), o.getShopName())))
                + MailLayout.small(b.getString("mail.order.show"))
                + MailLayout.close(esc(b.getString("mail.order.why")));
        return new String[] {subject, text.toString(), html};
    }

    /** Subject, text and HTML for the seller: what to prepare, never the pickup code (no network; unit-tested). */
    static String[] sellerMail(Order o, String sellerUrl) {
        String window = TimeUtil.formatWindow(o.getPickupWindow().getStart(), o.getPickupWindow().getEnd()).replace(" \u2013 ", " - ");
        String collect = o.getPaymentType() == PaymentType.CASH_ON_PICKUP
                ? "Collect " + o.getTotal().format() + " in cash at pickup."
                : "Paid online (" + o.getTotal().format() + "); collect nothing at pickup.";
        String subject = "New order #" + o.getId() + ": " + o.getItemCount() + " item(s), pickup " + window;
        StringBuilder text = new StringBuilder("A customer has confirmed an order at " + o.getShopName() + ".\n\n");
        StringBuilder rows = new StringBuilder();
        for (OrderItem i : o.getItems()) {
            text.append(i.getQuantity()).append(" x ").append(i.getTitle()).append("\n");
            rows.append("<li>").append(i.getQuantity()).append(" &times; ").append(esc(i.getTitle())).append("</li>");
        }
        text.append("\nPickup: ").append(window).append("\nCustomer: ").append(nz(o.getCustomerName())).append("\n")
                .append(collect).append("\nAsk for the 6-digit pickup code and enter it on Pickups to complete the order.\n")
                .append(sellerUrl).append("\n");
        String html = MailLayout.open("New order #" + o.getId())
                + MailLayout.p("A customer has confirmed an order at " + o.getShopName() + ". Please prepare the following items:")
                + "<ul style=\"font-size:15px;margin:0 0 16px;padding-left:20px\">" + rows + "</ul>"
                + MailLayout.tableOpen() + MailLayout.row("Pickup", window) + MailLayout.row("Customer", nz(o.getCustomerName()))
                + MailLayout.row("Payment", collect) + "</table>"
                + MailLayout.p("At pickup, ask for the 6-digit code and enter it on the Pickups page to complete the order.")
                + MailLayout.buttons(MailLayout.button(sellerUrl, "Open Pickups", true))
                + MailLayout.close("You receive this e-mail because your shop sells on SheshBazar.");
        return new String[] {subject, text.toString(), html};
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
