package com.sheshbazar.service;

import com.sheshbazar.exception.InsufficientStockException;
import com.sheshbazar.model.Batch;
import com.sheshbazar.model.BatchStatus;
import com.sheshbazar.model.ExpiryWindow;
import com.sheshbazar.model.FoodType;
import com.sheshbazar.model.ListingFactory;
import com.sheshbazar.model.Money;
import com.sheshbazar.model.OrderItem;
import com.sheshbazar.model.PickupWindow;
import com.sheshbazar.model.Product;
import com.sheshbazar.model.ProductCategory;
import com.sheshbazar.model.SingleItemListing;
import com.sheshbazar.repository.BatchRepository;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StockReservationTest {
    private static final Instant T0 = Instant.parse("2026-06-01T08:00:00Z");

    /**
     * In-memory stand-in for the JDBC repository. decrementStock mirrors
     * "UPDATE batches SET quantity = quantity - ? WHERE id = ? AND quantity >= ?" with a compare-and-set loop.
     */
    static final class InMemoryBatchRepository implements BatchRepository {
        final AtomicInteger quantity;
        final int initial;

        InMemoryBatchRepository(int quantity) {
            this.quantity = new AtomicInteger(quantity);
            this.initial = quantity;
        }

        @Override
        public boolean decrementStock(long batchId, int qty) {
            while (true) {
                int current = quantity.get();
                if (current < qty) {
                    return false;
                }
                if (quantity.compareAndSet(current, current - qty)) {
                    return true;
                }
            }
        }

        @Override
        public void restoreStock(long batchId, int qty) {
            quantity.updateAndGet(q -> Math.min(initial, q + qty));
        }

        @Override
        public Optional<Batch> findById(long id) {
            throw new UnsupportedOperationException();
        }

        @Override
        public long insert(Batch batch) {
            throw new UnsupportedOperationException();
        }

        @Override
        public boolean existsNumber(long productId, String batchNumber) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<Batch> findByShop(long shopId) {
            throw new UnsupportedOperationException();
        }

        @Override
        public List<ScanCandidate> findScanCandidates(Instant horizon) {
            throw new UnsupportedOperationException();
        }

        @Override
        public void updateStatus(long batchId, BatchStatus status) {
            throw new UnsupportedOperationException();
        }
    }

    private static SingleItemListing listingFor(int qty) {
        Product p = new Product();
        p.setId(1);
        p.setShopId(1);
        p.setName("Chicken Patty");
        p.setCategory(ProductCategory.BAKERY);
        p.setFoodType(FoodType.BAKERY);
        p.setPricing(Money.of(60), Money.of(30));
        Batch b = new Batch(1, "B-1", qty, T0.plus(Duration.ofHours(8)), T0);
        b.setId(11);
        return ListingFactory.singleItem(p, b, new PickupWindow(T0, T0.plus(Duration.ofHours(4))),
                new ExpiryWindow(T0, T0.plus(Duration.ofHours(7))), T0);
    }

    @Test
    void twoConcurrentBuyersForTheLastUnitOnlyOneWins() throws Exception {
        for (int round = 0; round < 50; round++) {
            InMemoryBatchRepository repo = new InMemoryBatchRepository(1);
            StockReserver reserver = new StockReserver(repo, null);
            SingleItemListing listing = listingFor(1);
            CountDownLatch start = new CountDownLatch(1);
            ExecutorService pool = Executors.newFixedThreadPool(2);
            Callable<Boolean> buyer = () -> {
                start.await();
                reserver.reserve(listing, 1);
                return true;
            };
            List<Future<Boolean>> results = new ArrayList<>(List.of(pool.submit(buyer), pool.submit(buyer)));
            start.countDown();
            int wins = 0;
            int losses = 0;
            for (Future<Boolean> f : results) {
                try {
                    f.get();
                    wins++;
                } catch (ExecutionException e) {
                    assertInstanceOf(InsufficientStockException.class, e.getCause());
                    losses++;
                }
            }
            pool.shutdown();
            assertEquals(1, wins, "exactly one buyer gets the last unit");
            assertEquals(1, losses);
            assertEquals(0, repo.quantity.get(), "stock never goes negative");
        }
    }

    @Test
    void manyBuyersNeverOversell() throws Exception {
        InMemoryBatchRepository repo = new InMemoryBatchRepository(5);
        StockReserver reserver = new StockReserver(repo, null);
        SingleItemListing listing = listingFor(5);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger sold = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            futures.add(pool.submit(() -> {
                start.await();
                try {
                    reserver.reserve(listing, 1);
                    sold.incrementAndGet();
                } catch (InsufficientStockException ignored) {
                    // expected for the losers
                }
                return null;
            }));
        }
        start.countDown();
        for (Future<?> f : futures) {
            f.get();
        }
        pool.shutdown();
        assertEquals(5, sold.get());
        assertEquals(0, repo.quantity.get());
    }

    @Test
    void releaseReturnsStockButNeverAboveInitial() {
        InMemoryBatchRepository repo = new InMemoryBatchRepository(3);
        StockReserver reserver = new StockReserver(repo, null);
        SingleItemListing listing = listingFor(3);
        reserver.reserve(listing, 2);
        assertEquals(1, repo.quantity.get());
        reserver.release(new OrderItem(listing.getId(), 11L, "Chicken Patty", 2, Money.of(42), Money.of(60)));
        assertEquals(3, repo.quantity.get());
        reserver.release(new OrderItem(listing.getId(), 11L, "Chicken Patty", 2, Money.of(42), Money.of(60)));
        assertEquals(3, repo.quantity.get());
    }

    @Test
    void requestingMoreThanStockFails() {
        StockReserver reserver = new StockReserver(new InMemoryBatchRepository(2), null);
        assertThrows(InsufficientStockException.class, () -> reserver.reserve(listingFor(2), 3));
    }
}
