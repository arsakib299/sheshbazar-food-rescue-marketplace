package com.sheshbazar.model;

import java.time.Instant;
import java.util.Arrays;
import java.util.List;

/** In-app message. Stored as an i18n key plus arguments so it renders in the reader's language. */
public class Notification {
    public static final String ARG_SEPARATOR = "\u001F";

    private long id;
    private long userId;
    private String messageKey;
    private String args;
    private String link;
    private boolean read;
    private Instant createdAt;

    public List<String> getArgList() {
        return args == null || args.isEmpty() ? List.of() : Arrays.asList(args.split(ARG_SEPARATOR, -1));
    }

    public static String joinArgs(Object... values) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) {
                sb.append(ARG_SEPARATOR);
            }
            sb.append(String.valueOf(values[i]).replace(ARG_SEPARATOR, " "));
        }
        return sb.toString();
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getUserId() {
        return userId;
    }

    public void setUserId(long userId) {
        this.userId = userId;
    }

    public String getMessageKey() {
        return messageKey;
    }

    public void setMessageKey(String messageKey) {
        this.messageKey = messageKey;
    }

    public String getArgs() {
        return args;
    }

    public void setArgs(String args) {
        this.args = args;
    }

    public String getLink() {
        return link;
    }

    public void setLink(String link) {
        this.link = link;
    }

    public boolean isRead() {
        return read;
    }

    public void setRead(boolean read) {
        this.read = read;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
