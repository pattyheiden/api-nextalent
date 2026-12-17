package com.nextalent.common;

import java.util.List;
import java.util.Map;

public final class Ratings {

    private Ratings() {
    }

    public static void validate(Map<String, Integer> ratings, List<String> criteria) {
        if (ratings == null || ratings.size() != criteria.size() || !ratings.keySet().containsAll(criteria)) {
            throw ApiException.validation("ratings must contain exactly: " + String.join(", ", criteria));
        }
        if (ratings.values().stream().anyMatch(value -> value == null || value < 1 || value > 5)) {
            throw ApiException.validation("Ratings must be between 1 and 5");
        }
    }

    public static int percent(Map<String, Integer> ratings) {
        int total = ratings.values().stream().mapToInt(Integer::intValue).sum();
        return Math.round(total * 100f / (ratings.size() * 5));
    }
}
