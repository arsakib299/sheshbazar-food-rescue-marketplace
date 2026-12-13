package com.sheshbazar.model;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DietaryTagsTest {

    @Test
    void storedAsCommaSeparatedNamesInFormOrder() {
        DietaryTags t = DietaryTags.fromParams(new String[] {"MILK", "vegetarian", "nonsense", "HALAL"});
        assertEquals("VEGETARIAN,HALAL,MILK", t.toDb());
        assertEquals(t, DietaryTags.fromDb("MILK,HALAL,VEGETARIAN"));
        assertNull(DietaryTags.NONE.toDb());
        assertTrue(DietaryTags.fromDb(null).isEmpty());
        assertTrue(DietaryTags.fromDb("OLD_TAG").isEmpty(), "unknown names from old rows are ignored");
    }

    @Test
    void veganImpliesVegetarianAndShowsOneBadge() {
        DietaryTags t = DietaryTags.fromParams(new String[] {"VEGAN"});
        assertTrue(t.has(DietaryTag.VEGETARIAN));
        assertEquals(List.of(DietaryTag.VEGAN), t.getBadges());
    }

    @Test
    void contradictionsAreRejected() {
        assertEquals("diet.error.veganAnimal",
                assertThrows(IllegalArgumentException.class, () -> DietaryTags.fromParams(new String[] {"VEGAN", "MILK"})).getMessage());
        assertEquals("diet.error.vegetarianFish",
                assertThrows(IllegalArgumentException.class, () -> DietaryTags.fromParams(new String[] {"VEGETARIAN", "FISH"})).getMessage());
        assertEquals("diet.error.noAllergens",
                assertThrows(IllegalArgumentException.class, () -> DietaryTags.fromParams(new String[] {"NO_ALLERGENS", "NUTS"})).getMessage());
    }

    @Test
    void freeFromOnlyWhenTheSellerStatedTheAllergens() {
        assertFalse(DietaryTags.fromParams(new String[] {"VEGETARIAN"}).isFreeFrom(DietaryTag.NUTS), "nothing stated");
        assertTrue(DietaryTags.fromParams(new String[] {"NO_ALLERGENS"}).isFreeFrom(DietaryTag.NUTS));
        assertTrue(DietaryTags.fromParams(new String[] {"MILK"}).isFreeFrom(DietaryTag.NUTS));
        assertFalse(DietaryTags.fromParams(new String[] {"MILK"}).isFreeFrom(DietaryTag.MILK));
    }

    private static DietaryTags typed(String... values) {
        return DietaryTags.fromParams(values);
    }

    @Test
    void sellersCanAddTheirOwnEntries() {
        DietaryTags t = typed("MILK", "+  sesame ", "+Sesame", "+মধু", "+<b>x</b>");
        assertEquals(List.of("Sesame", "মধু", "B x /b"), t.getOwn(), "tidied, no duplicates, no markup");
        assertEquals("MILK,+Sesame,+মধু,+B x /b", t.toDb());
        assertEquals(t, DietaryTags.fromDb(t.toDb()));
        assertFalse(typed("+Sesame").isEmpty());
        assertFalse(typed("+Sesame").isFreeFrom(DietaryTag.NUTS), "says nothing about nuts");
        assertTrue(typed("+ ").isEmpty());
    }

    @Test
    void typedStandardAllergensAreTickedToo() {
        assertEquals("MILK", typed("+milk").toDb());
        assertEquals("FISH,+চিংড়ি", typed("+চিংড়ি").toDb());
        assertEquals("NUTS,+Peanut butter", typed("+peanut butter").toDb(), "not dairy");
        assertEquals("MILK,+Cream cheese", typed("+cream cheese").toDb());
        assertEquals("+Coconut milk", typed("+coconut milk").toDb());
        assertEquals("diet.error.veganAnimal",
                assertThrows(IllegalArgumentException.class, () -> typed("VEGAN", "+Ghee")).getMessage());
    }

    @Test
    void ownEntriesHaveLimitsThatFitTheColumn() {
        assertEquals("diet.error.noAllergens",
                assertThrows(IllegalArgumentException.class, () -> typed("NO_ALLERGENS", "+Sesame")).getMessage());
        assertEquals("diet.error.ownTooLong",
                assertThrows(IllegalArgumentException.class, () -> typed("+" + "a".repeat(25))).getMessage());
        String[] many = new String[9];
        for (int i = 0; i < 9; i++) {
            many[i] = "+" + "x".repeat(23) + i;
        }
        assertEquals("diet.error.ownTooMany", assertThrows(IllegalArgumentException.class, () -> typed(many)).getMessage());
        String[] full = java.util.Arrays.copyOf(many, 16);
        System.arraycopy(new String[] {"VEGETARIAN", "HALAL", "NUTS", "MILK", "EGG", "GLUTEN", "SOY", "SOY"}, 0, full, 8, 8);
        assertTrue(typed(full).toDb().length() <= 300);
    }

    @Test
    void searchIgnoresFiltersOfTheWrongKind() {
        SearchCriteria c = new SearchCriteria(null, null, null, null, null, null, null, 20, DietaryTag.NUTS, DietaryTag.HALAL);
        assertNull(c.diet());
        assertNull(c.freeFrom());
    }
}
