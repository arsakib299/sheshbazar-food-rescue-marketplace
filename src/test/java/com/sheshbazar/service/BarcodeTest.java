package com.sheshbazar.service;

import com.sheshbazar.model.Barcode;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.model.ProductCategory;
import com.sheshbazar.policy.FoodSafetyPolicyFactory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BarcodeTest {

    @Test
    void onlyRealBarcodesAreAccepted() {
        assertEquals("3017620422003", Barcode.parse(" 3017620-422003 "));
        assertEquals("96385074", Barcode.parse("96385074"), "EAN-8");
        assertEquals("036000291452", Barcode.parse("036000291452"), "UPC-A");
        assertNull(Barcode.parse("3017620422004"), "wrong check digit");
        assertNull(Barcode.parse("12345"));
        assertNull(Barcode.parse(null));
        assertNull(Barcode.parse("abc"));
    }

    @Test
    void openFactsAnswerFillsTheForm() {
        BarcodeService.Found f = BarcodeService.read("{\"product\":{\"brands\":\"Nutella,Ferrero\",\"categories_tags\":[\"en:spreads\"],"
                + "\"product_name\":\"P\\u00e2te \\\"Duo\\\"\",\"quantity\":\"400 g e\"},\"status\":1}", true);
        assertEquals("Nutella P\u00e2te \"Duo\"", f.name());
        assertEquals("400 g", f.unit());
        assertEquals(ProductCategory.GROCERY, f.category());
        assertEquals(FoodType.PACKAGED, f.type());
        assertEquals(BarcodeService.Source.NONE, BarcodeService.read("{\"status\":0}", true).source());
        assertEquals(FoodType.NON_FOOD, BarcodeService.read("{\"product_name\":\"Shampoo\"}", false).type());
    }

    @Test
    void categoryAndTypeMustAgree() {
        assertTrue(ProductCategory.PERSONAL_CARE.fits(FoodType.NON_FOOD));
        assertFalse(ProductCategory.HOUSEHOLD.fits(FoodType.PACKAGED));
        assertFalse(ProductCategory.BAKERY.fits(FoodType.NON_FOOD));
        for (FoodType t : FoodType.values()) {
            assertNotNull(FoodSafetyPolicyFactory.forType(t), t.name());
        }
    }
}
