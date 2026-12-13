package com.sheshbazar.policy;

import com.sheshbazar.model.FoodType;

import java.util.EnumMap;
import java.util.Map;

/** Factory pattern: returns the safety policy for a food type. Collections: EnumMap lookup. */
public final class FoodSafetyPolicyFactory {
    private static final Map<FoodType, FoodSafetyPolicy> POLICIES = new EnumMap<>(FoodType.class);

    static {
        register(new CookedFoodPolicy());
        register(new BakeryPolicy());
        register(new PackagedPolicy());
        register(new ProducePolicy());
        register(new NonFoodPolicy());
    }

    private FoodSafetyPolicyFactory() {
    }

    private static void register(FoodSafetyPolicy policy) {
        POLICIES.put(policy.getFoodType(), policy);
    }

    public static FoodSafetyPolicy forType(FoodType type) {
        FoodSafetyPolicy policy = POLICIES.get(type);
        if (policy == null) {
            throw new IllegalArgumentException("No safety policy for " + type);
        }
        return policy;
    }
}
