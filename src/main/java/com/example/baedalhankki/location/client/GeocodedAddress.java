package com.example.baedalhankki.location.client;

import com.example.baedalhankki.location.entity.GeoPoint;

public record GeocodedAddress(String address, GeoPoint point) {
}
