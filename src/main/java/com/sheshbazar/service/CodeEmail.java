package com.sheshbazar.service;

import java.text.MessageFormat;
import java.util.Locale;
import java.util.ResourceBundle;

/**
 * Subject, plain text and HTML of an e-mail that carries a one-time code, in the reader's language. The texts come
 * from the message bundles under a prefix: {@code <prefix>.subject} ({0} = code), {@code .intro}, {@code .validity}
 * ({0} = minutes), {@code .ignore} and {@code .text} ({0} = code, {1} = minutes).
 */
final class CodeEmail {

    private CodeEmail() {
    }

    static String[] build(String prefix, String code, long minutes, Locale locale) {
        ResourceBundle b = ResourceBundle.getBundle("messages", locale == null ? Locale.ENGLISH : locale);
        String subject = MessageFormat.format(b.getString(prefix + ".subject"), code);
        String text = MessageFormat.format(b.getString(prefix + ".text"), code, minutes);
        String html = MailLayout.open(b.getString(prefix + ".title"))
                + MailLayout.p(b.getString(prefix + ".intro"))
                + MailLayout.code(b.getString("mail.codeLabel"), code)
                + MailLayout.p(MessageFormat.format(b.getString(prefix + ".validity"), minutes))
                + MailLayout.small(b.getString(prefix + ".ignore"))
                + MailLayout.close("");
        return new String[] {subject, text, html};
    }
}
