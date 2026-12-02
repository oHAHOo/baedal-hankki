package com.example.baedalhankki.location.dto;

import com.example.baedalhankki.restaurant.entity.Restaurant;

public record RestaurantLocationResponseDto(Long restaurantId, String address) {
    public static RestaurantLocationResponseDto from(Restaurant restaurant) {
        return new RestaurantLocationResponseDto(restaurant.getId(), restaurant.getAddress());
    }
}
