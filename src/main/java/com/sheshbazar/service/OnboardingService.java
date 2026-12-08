package com.sheshbazar.service;

import com.sheshbazar.model.Seller;
import com.sheshbazar.repository.OnboardingRepository;

import java.time.Clock;
import java.util.List;

/**
 * The getting-started checklist for a new shop: logo, opening hours, first product, first deal, phone
 * notifications and the QR poster. It is shown on the seller dashboard until every step is done.
 */
public class OnboardingService {
    private final OnboardingRepository repo;
    private final ShopService shopService;
    private final Clock clock;

    public OnboardingService(OnboardingRepository repo, ShopService shopService, Clock clock) {
        this.repo = repo;
        this.shopService = shopService;
        this.clock = clock;
    }

    /** One step: its message key suffix, whether it is done, where to do it and its icon. */
    public record Step(String key, boolean done, String link, String icon, boolean waiting) {
        public String getKey() {
            return key;
        }

        public boolean isDone() {
            return done;
        }

        public String getLink() {
            return link;
        }

        public String getIcon() {
            return icon;
        }

        /** The step cannot be done yet (a deal needs a verified shop). */
        public boolean isWaiting() {
            return waiting;
        }
    }

    public record Checklist(List<Step> steps) {
        public List<Step> getSteps() {
            return steps;
        }

        public long getDone() {
            return steps.stream().filter(Step::done).count();
        }

        public int getTotal() {
            return steps.size();
        }

        public boolean isComplete() {
            return getDone() == steps.size();
        }

        public int getPercent() {
            return (int) Math.round(100.0 * getDone() / steps.size());
        }

        /** The first step not done yet: the one the dashboard highlights. */
        public String getNextKey() {
            return steps.stream().filter(s -> !s.done() && !s.waiting()).map(Step::key).findFirst().orElse(null);
        }
    }

    public Checklist checklist(Seller seller) {
        OnboardingRepository.Progress p = repo.progress(seller.getShop().getId(), seller.getId());
        return checklist(p, seller.canPublish());
    }

    static Checklist checklist(OnboardingRepository.Progress p, boolean canPublish) {
        return new Checklist(List.of(
                new Step("logo", p.logo(), "/seller/shop#photos", "image", false),
                new Step("hours", p.hours(), "/seller/shop#shop-form-h", "clock", false),
                new Step("product", p.product(), "/seller/products#add-product", "box-seam", false),
                new Step("deal", p.deal(), "/seller/products", "megaphone", !p.deal() && !canPublish),
                new Step("phone", p.phone(), "/seller/dashboard#phone-app", "bell", false),
                new Step("poster", p.poster(), "/seller/poster", "qr-code", false)));
    }

    public void posterOpened(long sellerId) {
        repo.markPosterOpened(shopService.shopOf(sellerId).getId(), clock.instant());
    }
}
