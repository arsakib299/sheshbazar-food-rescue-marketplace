package com.sheshbazar.model;

/** Inheritance: platform administrator (verification, moderation, demo clock). */
public class Admin extends User {

    @Override
    public Role getRole() {
        return Role.ADMIN;
    }

    @Override
    public String getHomePath() {
        return "/admin/dashboard";
    }
}
