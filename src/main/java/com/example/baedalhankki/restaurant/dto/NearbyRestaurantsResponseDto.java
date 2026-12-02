package com.example.baedalhankki.restaurant.dto;

import java.util.List;

public record NearbyRestaurantsResponseDto(double radiusKm, int page, int size, boolean hasNext,
        List<NearbyRestaurantResponseDto> restaurants) {
    public NearbyRestaurantsResponseDto {
        restaurants = List.copyOf(restaurants);
    }
}
