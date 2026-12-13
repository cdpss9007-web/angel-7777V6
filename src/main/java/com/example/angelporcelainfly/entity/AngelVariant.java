package com.example.angelporcelainfly.entity;

import net.minecraft.util.StringRepresentable;

public enum AngelVariant implements StringRepresentable {
    LYRE(0, "lyre", "item.angelporcelainfly.angel_porcelain_fly_statue"),
    HORN(1, "horn", "item.angelporcelainfly.angel_porcelain_horn_statue"),
    SCROLL_BOOK(2, "scroll_book", "item.angelporcelainfly.angel_porcelain_scroll_statue"),
    LIGHT_ORB(3, "light_orb", "item.angelporcelainfly.angel_porcelain_orb_statue"),
    SWORD(4, "sword", "item.angelporcelainfly.angel_porcelain_sword_statue"),
    SHIELD(5, "shield", "item.angelporcelainfly.angel_porcelain_shield_statue"),
    EMPTY_HAND(6, "empty_hand", "item.angelporcelainfly.angel_porcelain_empty_statue");

    private static final AngelVariant[] BY_ID = values();
    private final int id;
    private final String name;
    private final String translationKey;

    AngelVariant(int id, String name, String translationKey) {
        this.id = id;
        this.name = name;
        this.translationKey = translationKey;
    }

    public int getId() {
        return this.id;
    }

    public String getTranslationKey() {
        return this.translationKey;
    }

    public static AngelVariant byId(int id) {
        if (id < 0 || id >= BY_ID.length) {
            return LYRE;
        }
        return BY_ID[id];
    }

    @Override
    public String getSerializedName() {
        return this.name;
    }
}
