package com.sheshbazar.service.event;

import com.sheshbazar.model.AlertThreshold;
import com.sheshbazar.model.Batch;
import com.sheshbazar.service.notification.Notifier;

/** Observer pattern (concrete observer): turns expiry events into seller notifications. */
public class ExpiryAlertNotifier implements ExpiryListener {
    private final Notifier notifier;

    public ExpiryAlertNotifier(Notifier notifier) {
        this.notifier = notifier;
    }

    @Override
    public void onThresholdCrossed(Batch batch, long sellerId, AlertThreshold threshold) {
        notifier.send(sellerId, "notify.batchExpiring", "/seller/dashboard",
                batch.getProductName(), batch.getBatchNumber(), threshold.getHours());
    }

    @Override
    public void onExpired(Batch batch, long sellerId) {
        notifier.send(sellerId, "notify.batchExpired", "/seller/products",
                batch.getProductName(), batch.getBatchNumber());
    }
}
