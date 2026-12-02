package com.example.baedalhankki.restaurant.dto;

public record NearbyRestaurantResponseDto(Long restaurantId, String name, String address,
        int deliveryFee, int distanceMeters) {
}
