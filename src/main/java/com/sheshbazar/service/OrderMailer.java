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
        String window = TimeUtil.formatWindow(o.getPickupWindow().getStart(), o.getPickupWindow().getEnd());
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

        String html = "<div style=\"font-family:Arial,sans-serif;max-width:520px;margin:auto;color:#1f2937\">"
                + "<h2 style=\"color:#1b6f41;margin:0 0 12px\">SheshBazar</h2>"
                + "<p>" + esc(MessageFormat.format(b.getString("mail.order.intro"), o.getShopName())) + "</p>"
                + "<p style=\"margin:16px 0 4px;color:#6b7280\">" + esc(b.getString("mail.order.code")) + "</p>"
                + "<p style=\"font-size:34px;font-weight:bold;letter-spacing:6px;margin:0 0 16px\">" + o.getPickupCode() + "</p>"
                + "<p style=\"margin:4px 0\"><strong>" + esc(b.getString("mail.order.where")) + ":</strong> "
                + esc(o.getShopName()) + ", " + esc(nz(o.getShopAddress())) + "</p>"
                + "<p style=\"margin:4px 0 16px\"><strong>" + esc(b.getString("mail.order.when")) + ":</strong> " + esc(window) + "</p>"
                + "<table style=\"border-collapse:collapse;font-size:15px;width:100%\">" + rows
                + "<tr><td style=\"padding:8px 12px 4px 0;border-top:1px solid #e5e7eb\"><strong>" + esc(b.getString("mail.order.total"))
                + "</strong></td><td style=\"padding:8px 0 4px;border-top:1px solid #e5e7eb;text-align:right\"><strong>"
                + o.getTotal().format() + "</strong></td></tr></table>"
                + "<p style=\"color:#1b6f41;margin:4px 0 16px\">" + esc(saved) + "</p>"
                + "<p style=\"margin:4px 0\">" + esc(payment) + ". " + esc(due) + "</p>"
                + "<p style=\"margin:20px 0\"><a href=\"" + esc(orderUrl) + "\" style=\"background:#1b6f41;color:#fff;padding:10px 18px;"
                + "border-radius:8px;text-decoration:none;font-weight:bold\">" + esc(b.getString("mail.order.open")) + "</a></p>"
                + "<p style=\"color:#6b7280;font-size:13px\">" + esc(b.getString("mail.order.show")) + "</p></div>";
        return new String[] {subject, text.toString(), html};
    }

    /** Subject, text and HTML for the seller: what to prepare, never the pickup code (no network; unit-tested). */
    static String[] sellerMail(Order o, String sellerUrl) {
        String window = TimeUtil.formatWindow(o.getPickupWindow().getStart(), o.getPickupWindow().getEnd());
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
        String html = "<div style=\"font-family:Arial,sans-serif;max-width:520px;margin:auto;color:#1f2937\">"
                + "<h2 style=\"color:#1b6f41;margin:0 0 12px\">SheshBazar</h2>"
                + "<p>A customer has confirmed an order at <strong>" + esc(o.getShopName()) + "</strong>.</p>"
                + "<ul style=\"font-size:15px\">" + rows + "</ul>"
                + "<p style=\"margin:4px 0\"><strong>Pickup:</strong> " + esc(window) + "</p>"
                + "<p style=\"margin:4px 0\"><strong>Customer:</strong> " + esc(nz(o.getCustomerName())) + "</p>"
                + "<p style=\"margin:4px 0 16px\">" + esc(collect) + "</p>"
                + "<p>Ask for the 6-digit pickup code and enter it on Pickups to complete the order.</p>"
                + "<p style=\"margin:20px 0\"><a href=\"" + esc(sellerUrl) + "\" style=\"background:#1b6f41;color:#fff;padding:10px 18px;"
                + "border-radius:8px;text-decoration:none;font-weight:bold\">Open Pickups</a></p></div>";
        return new String[] {subject, text.toString(), html};
    }

    private static String nz(String s) {
        return s == null ? "" : s;
    }

    private static String esc(String s) {
        return s == null ? "" : s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
