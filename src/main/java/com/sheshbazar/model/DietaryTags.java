package com.sheshbazar.model;

import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * The dietary tags of a product, a deal or a daily box (value object). Stored as a comma-separated list of tag
 * names (e.g. "VEGETARIAN,MILK"), searched with FIND_IN_SET. Vegan implies vegetarian. Unknown names are ignored,
 * so a tag removed in a later version never breaks old rows.
 */
public final class DietaryTags {
    public static final DietaryTags NONE = new DietaryTags(EnumSet.noneOf(DietaryTag.class));

    /** All tags in form order: diets first, then "no allergens", then the allergens. */
    public static final List<DietaryTag> DIETS =
            Arrays.stream(DietaryTag.values()).filter(DietaryTag::isDiet).toList();
    public static final List<DietaryTag> ALLERGENS =
            Arrays.stream(DietaryTag.values()).filter(DietaryTag::isAllergen).toList();

    private final Set<DietaryTag> tags;

    private DietaryTags(Set<DietaryTag> tags) {
        this.tags = Collections.unmodifiableSet(tags);
    }

    /** Tags as ticked by a seller; throws IllegalArgumentException with a message key when they contradict. */
    public static DietaryTags of(Iterable<DietaryTag> chosen) {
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
        if (set.contains(DietaryTag.NO_ALLERGENS) && set.stream().anyMatch(DietaryTag::isAllergen)) {
            throw new IllegalArgumentException("diet.error.noAllergens");
        }
        return set.isEmpty() ? NONE : new DietaryTags(set);
    }

    /** From form values (checkbox names); unknown values are ignored. */
    public static DietaryTags fromParams(String[] values) {
        if (values == null) {
            return NONE;
        }
        return of(Arrays.stream(values).map(DietaryTag::parse).filter(Objects::nonNull).toList());
    }

    /** From the database column; never throws (old or hand-edited rows are read as they are). */
    public static DietaryTags fromDb(String csv) {
        if (csv == null || csv.isBlank()) {
            return NONE;
        }
        EnumSet<DietaryTag> set = EnumSet.noneOf(DietaryTag.class);
        for (String part : csv.split(",")) {
            DietaryTag t = DietaryTag.parse(part);
            if (t != null) {
                set.add(t);
            }
        }
        return set.isEmpty() ? NONE : new DietaryTags(set);
    }

    /** The column value, or null when there are no tags. */
    public String toDb() {
        return tags.isEmpty() ? null : tags.stream().map(Enum::name).collect(Collectors.joining(","));
    }

    public boolean has(DietaryTag t) {
        return tags.contains(t);
    }

    public boolean isEmpty() {
        return tags.isEmpty();
    }

    /** True when the seller said which allergens it has (some ticked, or "no allergens"). */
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
        return o instanceof DietaryTags other && tags.equals(other.tags);
    }

    @Override
    public int hashCode() {
        return tags.hashCode();
    }

    @Override
    public String toString() {
        return String.valueOf(toDb());
    }
}
