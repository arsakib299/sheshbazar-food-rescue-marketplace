package com.sheshbazar.service.event;

import com.sheshbazar.model.AlertThreshold;
import com.sheshbazar.model.Batch;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Observer pattern (subject): fans expiry events out to all registered listeners. */
public class ExpiryEventPublisher {
    private final List<ExpiryListener> listeners = new CopyOnWriteArrayList<>();

    public void subscribe(ExpiryListener listener) {
        listeners.add(listener);
    }

    public void thresholdCrossed(Batch batch, long sellerId, AlertThreshold threshold) {
        listeners.forEach(l -> l.onThresholdCrossed(batch, sellerId, threshold));
    }

    public void expired(Batch batch, long sellerId) {
        listeners.forEach(l -> l.onExpired(batch, sellerId));
    }
}
