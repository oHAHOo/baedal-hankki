package com.example.baedalhankki.location.entity;

import com.example.baedalhankki.global.exception.ApiException;
import com.example.baedalhankki.global.exception.ErrorCode;

public record GeoPoint(double latitude, double longitude) {
    public static final double EARTH_RADIUS_KM = 6371.0088;

    public GeoPoint {
        if (!Double.isFinite(latitude) || !Double.isFinite(longitude)
                || latitude < -90 || latitude > 90 || longitude < -180 || longitude > 180) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }
    }

    public GeoBounds bounds(double radiusKm) {
        if (!Double.isFinite(radiusKm) || radiusKm <= 0) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }
        double angle = radiusKm / EARTH_RADIUS_KM;
        double lat = Math.toRadians(latitude);
        double minLat = Math.max(-Math.PI / 2, lat - angle);
        double maxLat = Math.min(Math.PI / 2, lat + angle);
        boolean allLongitudes = minLat <= -Math.PI / 2 || maxLat >= Math.PI / 2;
        double longitudeDelta = allLongitudes ? Math.PI : Math.asin(Math.min(1, Math.sin(angle) / Math.cos(lat)));
        return new GeoBounds(Math.toDegrees(minLat), Math.toDegrees(maxLat),
                normalize(longitude - Math.toDegrees(longitudeDelta)),
                normalize(longitude + Math.toDegrees(longitudeDelta)), allLongitudes);
    }

    private double normalize(double longitude) {
        return ((longitude + 180) % 360 + 360) % 360 - 180;
    }
}
