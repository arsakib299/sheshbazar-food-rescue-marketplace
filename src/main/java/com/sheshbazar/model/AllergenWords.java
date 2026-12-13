package com.sheshbazar.model;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Recognises the standard allergens in what a seller types by hand ("peanut", "চিংড়ি"), so the customers' allergy
 * filter also works for food whose allergen was typed instead of ticked.
 */
final class AllergenWords {
    /** Words that mean exactly a standard option: the option is ticked and the typed word is not repeated. */
    private static final Map<String, DietaryTag> SAME = new HashMap<>();
    /** Foods that contain a standard allergen: the option is ticked and the typed word is kept. */
    private static final Map<String, DietaryTag> INCLUDES = new HashMap<>();

    static {
        put(SAME, DietaryTag.NUTS, "nut", "nuts", "বাদাম");
        put(SAME, DietaryTag.MILK, "milk", "দুধ");
        put(SAME, DietaryTag.EGG, "egg", "eggs", "ডিম");
        put(SAME, DietaryTag.GLUTEN, "wheat", "gluten", "wheat/gluten", "গম", "গ্লুটেন", "গম/গ্লুটেন");
        put(SAME, DietaryTag.FISH, "fish", "shellfish", "fish/shellfish", "মাছ", "মাছ/চিংড়ি");
        put(SAME, DietaryTag.SOY, "soy", "soya", "সয়া");

        put(INCLUDES, DietaryTag.NUTS, "peanut", "peanuts", "almond", "almonds", "cashew", "cashews", "walnut", "walnuts",
                "pistachio", "pistachios", "hazelnut", "hazelnuts", "চিনাবাদাম", "চীনাবাদাম", "কাজু", "কাজুবাদাম",
                "কাঠবাদাম", "আখরোট", "পেস্তা");
        put(INCLUDES, DietaryTag.MILK, "cheese", "butter", "ghee", "yogurt", "yoghurt", "curd", "cream", "paneer", "dairy",
                "পনির", "মাখন", "ঘি", "দই", "ছানা", "ক্রিম");
        put(INCLUDES, DietaryTag.EGG, "mayonnaise", "mayo", "মেয়োনিজ");
        put(INCLUDES, DietaryTag.GLUTEN, "flour", "semolina", "barley", "ময়দা", "আটা", "সুজি");
        put(INCLUDES, DietaryTag.FISH, "prawn", "prawns", "shrimp", "shrimps", "crab", "চিংড়ি", "কাঁকড়া", "ইলিশ", "শুঁটকি");
        put(INCLUDES, DietaryTag.SOY, "soybean", "soybeans", "tofu", "সয়াবিন");
    }

    /** "Coconut milk" and "peanut butter" are not dairy. */
    private static final Set<String> PLANT = Set.of("coconut", "almond", "oat", "soy", "soya", "rice", "cashew", "peanut",
            "nut", key("নারকেল"), key("সয়া"));

    private AllergenWords() {
    }

    private static void put(Map<String, DietaryTag> map, DietaryTag tag, String... words) {
        for (String w : words) {
            map.put(key(w), tag);
        }
    }

    /** Lower case, and one spelling for Bangla letters that can be typed as one or two characters. */
    private static String key(String text) {
        return java.text.Normalizer.normalize(text.trim().toLowerCase(Locale.ROOT), java.text.Normalizer.Form.NFC);
    }

    /** The standard option that says exactly the same, or null. */
    static DietaryTag same(String text) {
        return SAME.get(key(text));
    }

    /** Standard allergens found inside the typed text. */
    static Set<DietaryTag> includedIn(String text) {
        Set<DietaryTag> found = EnumSet.noneOf(DietaryTag.class);
        String all = key(text);
        String[] words = all.split("[^\\p{L}\\p{M}\\p{Nd}]+");
        boolean plantBased = java.util.Arrays.stream(words).anyMatch(PLANT::contains);
        for (String w : words) {
            DietaryTag t = INCLUDES.containsKey(w) ? INCLUDES.get(w) : SAME.get(w);
            if (t != null && (t != DietaryTag.MILK || !plantBased)) {
                found.add(t);
            }
        }
        return found;
    }
}
