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

    @Test
    void searchIgnoresFiltersOfTheWrongKind() {
        SearchCriteria c = new SearchCriteria(null, null, null, null, null, null, null, 20, DietaryTag.NUTS, DietaryTag.HALAL);
        assertNull(c.diet());
        assertNull(c.freeFrom());
    }
}
