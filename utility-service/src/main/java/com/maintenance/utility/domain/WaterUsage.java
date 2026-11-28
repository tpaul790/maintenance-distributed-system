package com.maintenance.utility.domain;

public record WaterUsage(double cold, double hot) {
    public static final WaterUsage ZERO = new WaterUsage(0.0, 0.0);
}
