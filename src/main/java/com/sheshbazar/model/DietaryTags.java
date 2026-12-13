package com.sheshbazar.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * The dietary tags of a product, a deal or a daily box (value object). Stored as a comma-separated list of tag
 * names (e.g. "VEGETARIAN,MILK"), searched with FIND_IN_SET. Vegan implies vegetarian. Unknown names are ignored,
 * so a tag removed in a later version never breaks old rows.
 *
 * <p>A seller can also type what else the food contains. Such an entry is stored in the same list with a "+" in front
 * (e.g. "MILK,+Sesame"). When the typed words name a standard allergen, that allergen is ticked as well.
 */
public final class DietaryTags {
    public static final DietaryTags NONE = new DietaryTags(EnumSet.noneOf(DietaryTag.class), List.of());

    /** All tags in form order: diets first, then "no allergens", then the allergens. */
    public static final List<DietaryTag> DIETS =
            Arrays.stream(DietaryTag.values()).filter(DietaryTag::isDiet).toList();
    public static final List<DietaryTag> ALLERGENS =
            Arrays.stream(DietaryTag.values()).filter(DietaryTag::isAllergen).toList();

    /** Marks an entry the seller typed. */
    public static final String OWN = "+";
    /** Limits that always fit the 300-character column together with every standard tag. */
    public static final int MAX_OWN = 8;
    public static final int MAX_OWN_LENGTH = 24;

    private final Set<DietaryTag> tags;
    private final List<String> own;

    private DietaryTags(Set<DietaryTag> tags, List<String> own) {
        this.tags = Collections.unmodifiableSet(tags);
        this.own = List.copyOf(own);
    }

    /** Tags as ticked by a seller; throws IllegalArgumentException with a message key when they contradict. */
    public static DietaryTags of(Iterable<DietaryTag> chosen) {
        return of(chosen, List.of());
    }

    private static DietaryTags of(Iterable<DietaryTag> chosen, List<String> own) {
        EnumSet<DietaryTag> set = EnumSet.noneOf(DietaryTag.class);
        if (chosen != null) {
            for (DietaryTag t : chosen) {
                if (t != null) {
                    set.add(t);
                }
            }
        }
        if (set.contains(DietaryTag.VEGAN)) {
            set.add(DietaryTag.VEGETARIAN);
            if (set.contains(DietaryTag.MILK) || set.contains(DietaryTag.EGG)) {
                throw new IllegalArgumentException("diet.error.veganAnimal");
            }
        }
        if (set.contains(DietaryTag.VEGETARIAN) && set.contains(DietaryTag.FISH)) {
            throw new IllegalArgumentException("diet.error.vegetarianFish");
        }
        if (set.contains(DietaryTag.NO_ALLERGENS) && (!own.isEmpty() || set.stream().anyMatch(DietaryTag::isAllergen))) {
            throw new IllegalArgumentException("diet.error.noAllergens");
        }
        return set.isEmpty() && own.isEmpty() ? NONE : new DietaryTags(set, own);
    }

    /** From form values: checkbox names (unknown ones are ignored) and typed entries starting with {@link #OWN}. */
    public static DietaryTags fromParams(String[] values) {
        if (values == null) {
            return NONE;
        }
        Set<DietaryTag> chosen = EnumSet.noneOf(DietaryTag.class);
        Map<String, String> own = new LinkedHashMap<>();
        for (String value : values) {
            if (value == null || !value.trim().startsWith(OWN)) {
                DietaryTag t = DietaryTag.parse(value);
                if (t != null) {
                    chosen.add(t);
                }
                continue;
            }
            String text = clean(value);
            if (text.isEmpty()) {
                continue;
            }
            if (text.length() > MAX_OWN_LENGTH) {
                throw new IllegalArgumentException("diet.error.ownTooLong");
            }
            DietaryTag same = AllergenWords.same(text);
            if (same != null) {
                chosen.add(same);
            } else {
                chosen.addAll(AllergenWords.includedIn(text));
                own.putIfAbsent(text.toLowerCase(Locale.ROOT), text);
            }
        }
        if (own.size() > MAX_OWN) {
            throw new IllegalArgumentException("diet.error.ownTooMany");
        }
        return of(chosen, List.copyOf(own.values()));
    }

    /** Keeps letters (any language), digits and simple punctuation; "  sesame  seeds" becomes "Sesame seeds". */
    private static String clean(String value) {
        String text = value.replaceAll("[^\\p{L}\\p{M}\\p{Nd}\\u200c\\u200d ()/%.-]", " ").replaceAll("\\s+", " ").trim();
        return text.isEmpty() ? text : text.substring(0, 1).toUpperCase(Locale.ROOT) + text.substring(1);
    }

    /** From the database column; never throws (old or hand-edited rows are read as they are). */
    public static DietaryTags fromDb(String csv) {
        if (csv == null || csv.isBlank()) {
            return NONE;
        }
        EnumSet<DietaryTag> set = EnumSet.noneOf(DietaryTag.class);
        List<String> own = new ArrayList<>();
        for (String part : csv.split(",")) {
            DietaryTag t = DietaryTag.parse(part);
            if (t != null) {
                set.add(t);
            } else if (part.startsWith(OWN) && part.length() > 1) {
                own.add(part.substring(1));
            }
        }
        return set.isEmpty() && own.isEmpty() ? NONE : new DietaryTags(set, own);
    }

    /** The column value, or null when there are no tags. */
    public String toDb() {
        return isEmpty() ? null : Stream.concat(tags.stream().map(Enum::name), own.stream().map(o -> OWN + o))
                .collect(Collectors.joining(","));
    }

    public boolean has(DietaryTag t) {
        return tags.contains(t);
    }

    public boolean isEmpty() {
        return tags.isEmpty() && own.isEmpty();
    }

    /** What the seller typed under "Contains", e.g. "Sesame". */
    public List<String> getOwn() {
        return own;
    }

    /**
     * True when the seller said which standard allergens it has (some ticked, or "no allergens"). A typed entry alone
     * says nothing about nuts or milk, so it does not count.
     */
    public boolean isAllergensStated() {
        return tags.contains(DietaryTag.NO_ALLERGENS) || tags.stream().anyMatch(DietaryTag::isAllergen);
    }

    /** True when it suits a customer avoiding this allergen: allergens were stated and it is not one of them. */
    public boolean isFreeFrom(DietaryTag allergen) {
        return isAllergensStated() && !tags.contains(allergen);
    }

    /** Badges to show: diets (vegetarian is left out when vegan says it already), then allergens. */
    public List<DietaryTag> getBadges() {
        return tags.stream().filter(t -> !(t == DietaryTag.VEGETARIAN && tags.contains(DietaryTag.VEGAN))).toList();
    }

    /** Set of names, for checking boxes in the forms: ${tags.names.contains('VEGAN')}. */
    public Set<String> getNames() {
        return tags.stream().map(Enum::name).collect(Collectors.toUnmodifiableSet());
    }

    public Set<DietaryTag> asSet() {
        return tags;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof DietaryTags other && tags.equals(other.tags) && own.equals(other.own);
    }

    @Override
    public int hashCode() {
        return Objects.hash(tags, own);
    }

    @Override
    public String toString() {
        return String.valueOf(toDb());
    }
}
