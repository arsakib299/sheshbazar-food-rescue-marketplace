package com.sheshbazar.service;

import com.sheshbazar.model.Batch;
import com.sheshbazar.model.BatchStatus;
import com.sheshbazar.model.Donation;
import com.sheshbazar.model.DonationStatus;
import com.sheshbazar.model.ExpiryWindow;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.model.ListingFactory;
import com.sheshbazar.model.ListingStatus;
import com.sheshbazar.model.Money;
import com.sheshbazar.model.Ngo;
import com.sheshbazar.model.NgoKind;
import com.sheshbazar.model.PickupWindow;
import com.sheshbazar.model.Product;
import com.sheshbazar.model.ProductCategory;
import com.sheshbazar.model.RescueBoxListing;
import com.sheshbazar.model.Shop;
import com.sheshbazar.model.SingleItemListing;
import com.sheshbazar.service.StockReservationTest.InMemoryBatchRepository;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DonationServiceTest {
    private static final Instant T0 = Instant.parse("2026-12-13T08:00:00Z");
    private static final Duration BUFFER = Duration.ofMinutes(30);

    private static SingleItemListing listing(FoodType type, int stock, Duration untilExpiry) {
        Product p = new Product();
        p.setId(1);
        p.setShopId(7);
        p.setName("Khichuri");
        p.setCategory(ProductCategory.MEALS);
        p.setFoodType(type);
        p.setPricing(Money.of(120), Money.of(60));
        Batch b = new Batch(1, "B-1", stock, T0.plus(untilExpiry), T0);
        b.setId(11);
        return ListingFactory.singleItem(p, b, new PickupWindow(T0, T0.plus(Duration.ofHours(4))),
                new ExpiryWindow(T0, T0.plus(Duration.ofHours(3))), T0);
    }

    private static Ngo ngo(String email, String lang) {
        return new Ngo(3, "Asha <Kitchen>", NgoKind.KITCHEN, "Meals for children", "1 Road", "Rina", email, "01711111111", 1, "Dhanmondi", null, lang, true, Ngo.isDemoAddress(email));
    }

    private static Donation donation(String email, String lang) {
        Donation d = Donation.offer(listing(FoodType.COOKED, 5, Duration.ofHours(8)), List.of(ngo(email, lang)), 4, "Bring a box",
                "482913", T0.plus(Duration.ofHours(3)), T0);
        Shop s = new Shop();
        s.setName("Golden Crust");
        s.setAddress("12 Road");
        s.setArea("Dhanmondi");
        d.setShop(s);
        d.setSellerMobile("01799999999");
        d.setLang(lang);
        return d;
    }

    @Test
    void collectionClosesBeforeTheFoodSafetyLimit() {
        assertEquals(T0.plus(Duration.ofHours(7)),
                DonationService.latestCollection(listing(FoodType.COOKED, 5, Duration.ofHours(8)), BUFFER),
                "cooked food: one hour before expiry");
        assertEquals(T0.plus(Duration.ofMinutes(450)),
                DonationService.latestCollection(listing(FoodType.PACKAGED, 5, Duration.ofHours(8)), BUFFER),
                "packaged food: the platform buffer");
    }

    @Test
    void endedListingCanStillBeDonatedWhileTheFoodIsSafe() {
        SingleItemListing l = listing(FoodType.COOKED, 5, Duration.ofHours(8));
        l.setStatus(ListingStatus.EXPIRED);
        DonationService.Plan plan = DonationService.plan(l, T0, BUFFER, 3);
        assertTrue(plan.isPossible());
        assertEquals(T0.plus(Duration.ofHours(2)), plan.suggested());
    }

    @Test
    void unsafeOrUnavailableFoodCannotBeDonated() {
        SingleItemListing soon = listing(FoodType.COOKED, 5, Duration.ofMinutes(100));
        assertEquals("donate.blocked.tooLate", DonationService.plan(soon, T0, BUFFER, 3).blockedKey());

        SingleItemListing expired = listing(FoodType.PACKAGED, 5, Duration.ofHours(8));
        expired.getBatch().setStatus(BatchStatus.EXPIRED);
        assertEquals("donate.blocked.tooLate", DonationService.plan(expired, T0, BUFFER, 3).blockedKey());

        SingleItemListing reported = listing(FoodType.PACKAGED, 5, Duration.ofHours(8));
        reported.setStatus(ListingStatus.PAUSED);
        reported.setReportCount(3);
        assertEquals("donate.blocked.removed", DonationService.plan(reported, T0, BUFFER, 3).blockedKey());

        SingleItemListing empty = listing(FoodType.PACKAGED, 5, Duration.ofHours(8));
        empty.getBatch().setQuantity(0);
        assertEquals("donate.blocked.noStock", DonationService.plan(empty, T0, BUFFER, 3).blockedKey());
    }

    @Test
    void boxesCloseWithTheirPickupWindow() {
        RescueBoxListing box = ListingFactory.rescueBox(7, "Box", null, ProductCategory.BAKERY, FoodType.BAKERY,
                Money.of(100), Money.of(250), 4, new PickupWindow(T0, T0.plus(Duration.ofHours(2))),
                new ExpiryWindow(T0, T0.plus(Duration.ofMinutes(90))), T0);
        assertEquals(T0.plus(Duration.ofHours(2)), DonationService.latestCollection(box, BUFFER));
        assertNull(Donation.offer(box, List.of(ngo("a@b.org", "en")), 1, null, "000000", T0.plus(Duration.ofHours(2)), T0).getBatchId());
    }

    @Test
    void partnerHasAnHourToAnswerAndAlwaysTimeToTravel() {
        SingleItemListing l = listing(FoodType.PACKAGED, 5, Duration.ofHours(8));
        Donation relaxed = Donation.offer(l, List.of(ngo("a@b.org", "en")), 1, null, "000000", T0.plus(Duration.ofHours(5)), T0);
        assertEquals(T0.plus(Duration.ofMinutes(60)), relaxed.getRespondBy());
        Donation urgent = Donation.offer(l, List.of(ngo("a@b.org", "en")), 1, null, "000000", T0.plus(Duration.ofHours(1)), T0);
        assertEquals(T0.plus(Duration.ofMinutes(30)), urgent.getRespondBy(), "30 minutes left to travel");
        assertTrue(urgent.isAnswerableAt(T0.plus(Duration.ofMinutes(29))));
        assertFalse(urgent.isAnswerableAt(T0.plus(Duration.ofMinutes(30))));
    }

    @Test
    void finishedDonationsNeverMoveAgain() {
        assertTrue(DonationStatus.OFFERED.canTransitionTo(DonationStatus.ACCEPTED));
        assertFalse(DonationStatus.OFFERED.canTransitionTo(DonationStatus.COLLECTED), "must be accepted first");
        assertTrue(DonationStatus.ACCEPTED.canTransitionTo(DonationStatus.MISSED));
        for (DonationStatus s : DonationStatus.values()) {
            assertEquals(s.isOpen(), !s.allowedNext().isEmpty(), s.name());
        }
    }

    @Test
    void offeredFoodLeavesTheStockAndReturnsWhenNotCollected() {
        InMemoryBatchRepository repo = new InMemoryBatchRepository(5);
        StockReserver stock = new StockReserver(repo, null);
        Donation d = donation("a@b.org", "en");
        stock.reserve(listing(FoodType.COOKED, 5, Duration.ofHours(8)), d.getQuantity());
        assertEquals(1, repo.quantity.get());
        stock.release(d);
        assertEquals(5, repo.quantity.get());
    }

    @Test
    void onlyTheAcceptedMailHasTheCodeAndEverythingIsEscaped() {
        Donation d = donation("a@b.org", "en");
        String[] offer = DonationMailer.mail(d, d.getOffers().get(0).ngo(), "offer", "https://x.test/donation?t=1&lang=en");
        assertFalse(offer[1].contains("482913"));
        assertFalse(offer[2].contains("482913"));
        assertFalse(offer[1].contains("01799999999"), "the seller's number is shared only after accepting");
        assertTrue(offer[1].contains("https://x.test/donation?t=1&lang=en"));
        assertTrue(offer[0].contains("4 x Khichuri"));

        String[] accepted = DonationMailer.mail(d, d.getOffers().get(0).ngo(), "accepted", "https://x.test/d");
        assertTrue(accepted[2].contains("482913"));
        assertTrue(accepted[2].contains("01799999999"));

        d.setNote("<script>alert(1)</script>");
        assertFalse(DonationMailer.mail(d, d.getOffers().get(0).ngo(), "offer", "https://x.test/d")[2].contains("<script>"));

        String[] cancelled = DonationMailer.mail(d, d.getOffers().get(0).ngo(), "cancelled", "https://x.test/d");
        assertFalse(cancelled[2].contains("https://x.test/d"), "nothing left to open");
        d.setLang("bn");
        assertTrue(DonationMailer.mail(d, ngo("a@b.org", "en"), "offer", "l")[0].contains("অনুদান"), "the seller's choice decides");
    }

    @Test
    void withLittleTimeTheOthersAreAskedSooner() {
        Donation d = Donation.offer(listing(FoodType.PACKAGED, 5, Duration.ofHours(8)), List.of(ngo("a@b.org", "en"), ngo("c@d.org", "en")),
                1, null, "000000", T0.plus(Duration.ofMinutes(60)), T0);
        assertEquals(T0.plus(Duration.ofMinutes(15)), d.getOffers().get(1).opensAt(), "half of the 30 minutes left to answer");
    }

    @Test
    void demoPartnersAreRecognisedByTheirAddress() {
        assertTrue(ngo("foodbank@sheshbazar.test", "en").isDemo());
        assertFalse(ngo("hello@asha.org", "en").isDemo());
    }

    @Test
    void severalOrganisationsCanBeAskedAndTheOneThatAcceptsIsNamed() {
        Ngo first = ngo("a@b.org", "en");
        Ngo second = new Ngo(4, "Second Home", NgoKind.ORPHANAGE, "Children", "2 Road", "Karim", "c@d.org", "01722222222",
                1, "Mirpur", null, "bn", true, false);
        Donation d = Donation.offer(listing(FoodType.PACKAGED, 5, Duration.ofHours(8)), List.of(first, second), 2, null,
                "000000", T0.plus(Duration.ofHours(3)), T0);
        assertNull(d.getNgo(), "nobody has accepted yet");
        assertEquals("Asha <Kitchen>, Second Home", d.getPartnerNames());
        Donation.Offer firstChoice = d.getOffers().get(0);
        Donation.Offer other = d.getOffers().get(1);
        assertTrue(firstChoice.isOpenAt(T0), "the first choice is asked at once");
        assertFalse(other.isOpenAt(T0.plus(Duration.ofMinutes(19))), "the others wait for their turn");
        assertTrue(other.isOpenAt(T0.plus(Duration.ofMinutes(20))));
        assertTrue(firstChoice.isOpenAt(T0.plus(Duration.ofMinutes(21))), "the first choice may still accept later");
        d.setNgo(second);
        assertEquals("Second Home", d.getPartnerNames());
    }

    /** Remembers who was e-mailed. */
    private static final class Outbox implements com.sheshbazar.service.notification.EmailSender {
        final java.util.concurrent.BlockingQueue<String> sent = new java.util.concurrent.LinkedBlockingQueue<>();

        @Override
        public boolean send(String to, String subject, String text, String html) {
            return sent.add(to);
        }

        @Override
        public boolean isEnabled() {
            return true;
        }

        List<String> next(int count) throws InterruptedException {
            List<String> got = new java.util.ArrayList<>();
            for (int i = 0; i < count; i++) {
                got.add(sent.poll(5, java.util.concurrent.TimeUnit.SECONDS));
            }
            assertNull(sent.poll(150, java.util.concurrent.TimeUnit.MILLISECONDS), "nobody else is e-mailed");
            return got;
        }
    }

    @Test
    void eachOrganisationGetsOnlyItsOwnMails() throws Exception {
        Donation d = donation("a@b.org", "en");
        Ngo first = ngo("first@x.org", "en");
        Ngo second = new Ngo(4, "Second", NgoKind.NGO, "x", "x", "x", "second@x.org", "01722222222", 1, "z", null, "bn", true, false);
        Ngo later = new Ngo(5, "Later", NgoKind.NGO, "x", "x", "x", "later@x.org", "01733333333", 1, "z", null, "bn", true, false);
        Donation.Offer o1 = new Donation.Offer(1, first, Donation.Answer.WAITING, T0, true);
        d.setOffers(List.of(o1, new Donation.Offer(2, second, Donation.Answer.WAITING, T0, true),
                new Donation.Offer(3, later, Donation.Answer.WAITING, T0.plus(Duration.ofMinutes(30)), false)));
        Outbox outbox = new Outbox();
        DonationMailer mailer = new DonationMailer(outbox, (x1, o) -> "https://x.test/" + o.id());
        mailer.offered(d, o1);
        assertEquals(List.of("first@x.org"), outbox.next(1));
        mailer.cancelled(d);
        assertEquals(List.of("first@x.org", "second@x.org"), outbox.next(2), "not the one that was never asked");
        d.setNgo(second);
        mailer.accepted(d);
        assertEquals(List.of("second@x.org"), outbox.next(1));
        d.setOffers(List.of(new Donation.Offer(1, ngo("demo@x.test", "en"), Donation.Answer.WAITING, T0, true)));
        mailer.offered(d, d.getOffers().get(0));
        outbox.next(0);
    }

    @Test
    void theOfferAlwaysSaysSomethingAboutAllergens() {
        Donation d = donation("a@b.org", "en");
        Ngo to = ngo("a@b.org", "en");
        assertTrue(DonationMailer.mail(d, to, "offer", "l")[1].contains("Allergens: Not stated"));
        d.setDietaryTags(com.sheshbazar.model.DietaryTags.fromParams(new String[] {"MILK", "+Sesame"}));
        assertTrue(DonationMailer.mail(d, to, "offer", "l")[1].contains("Allergens: Milk, Sesame"));
        d.setDietaryTags(com.sheshbazar.model.DietaryTags.fromParams(new String[] {"NO_ALLERGENS"}));
        assertTrue(DonationMailer.mail(d, to, "offer", "l")[1].contains("none of the common allergens"));
    }

    @Test
    void aDemoPartnerWithARealAddressIsMarkedButStillGetsMail() throws Exception {
        Ngo demo = new Ngo(6, "Shown to the teacher", NgoKind.ORPHANAGE, "x", "x", "x", "me@x.org", "01744444444", 1, "z", null, "bn", true, true);
        assertTrue(demo.isDemo() && demo.isReachable());
        assertFalse(ngo("foodbank@sheshbazar.test", "en").isReachable());
        Donation d = donation("a@b.org", "en");
        d.setOffers(List.of(new Donation.Offer(1, demo, Donation.Answer.WAITING, T0, true)));
        Outbox outbox = new Outbox();
        DonationMailer mailer = new DonationMailer(outbox, (x1, o) -> "l");
        assertTrue(mailer.reaches(d));
        mailer.offered(d, d.getOffers().get(0));
        assertEquals(List.of("me@x.org"), outbox.next(1));
    }

    @Test
    void whatsappMessageHasTheLinkButNeverTheCode() {
        Donation d = donation("a@b.org", "bn");
        Donation.Offer o = d.getOffers().get(0);
        DonationMailer mailer = new DonationMailer(new Outbox(), (x1, x) -> "https://x.test/donation?t=1.2.abc&lang=bn");
        String url = mailer.whatsapp(d, o);
        assertTrue(url.startsWith("https://wa.me/8801711111111?text="), url);
        assertFalse(url.contains(" ") || url.contains("+"), "fully encoded");
        String text = java.net.URLDecoder.decode(url.substring(url.indexOf("text=") + 5), java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(text.contains("https://x.test/donation?t=1.2.abc&lang=bn") && text.contains("4 x Khichuri"));
        d.setNgo(o.ngo());
        for (String t : List.of(text, DonationMailer.whatsappText(d, o.ngo(), "l"))) {
            assertFalse(t.contains("482913"));
        }
        assertNull(mailer.whatsapp(d, donation("demo@x.test", "en").getOffers().get(0)), "example numbers are never contacted");
    }

    @Test
    void cookedFoodIsCollectedWithinFourHoursAndNothingIsHeldLongerThanADay() {
        assertEquals(T0.plus(Duration.ofHours(4)),
                DonationService.plan(listing(FoodType.COOKED, 5, Duration.ofHours(20)), T0, BUFFER, 3).latest());
        assertEquals(T0.plus(Duration.ofHours(24)),
                DonationService.plan(listing(FoodType.PACKAGED, 5, Duration.ofDays(10)), T0, BUFFER, 3).latest());
        assertEquals(T0.plus(Duration.ofHours(2)),
                DonationService.plan(listing(FoodType.COOKED, 5, Duration.ofHours(3)), T0, BUFFER, 3).latest(), "never past the expiry buffer");
    }
}
