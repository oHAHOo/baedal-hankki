package com.example.baedalhankki.location.entity;

public record GeoBounds(double minLatitude, double maxLatitude, double minLongitude,
        double maxLongitude, boolean allLongitudes) {
    public boolean crossesDateLine() {
        return minLongitude > maxLongitude;
    }
}
