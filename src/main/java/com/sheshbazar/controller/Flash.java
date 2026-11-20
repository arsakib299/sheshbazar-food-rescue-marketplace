package com.sheshbazar.controller;

import java.io.Serializable;
import java.util.Arrays;
import java.util.List;

/** One-time message shown after a redirect (Post/Redirect/Get). Type is a Bootstrap alert tone. */
public record Flash(String type, String key, List<String> args) implements Serializable {

    public static Flash of(String type, String key, Object... args) {
        return new Flash(type, key, Arrays.stream(args).map(String::valueOf).toList());
    }

    public String getType() {
        return type;
    }

    public String getKey() {
        return key;
    }

    public List<String> getArgs() {
        return args;
    }
}
