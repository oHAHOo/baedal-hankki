package com.example.baedalhankki.restaurant.facade;

import com.example.baedalhankki.location.service.LocationService;
import com.example.baedalhankki.restaurant.service.NearbyRestaurantService;
import com.example.baedalhankki.restaurant.dto.NearbyRestaurantsResponseDto;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class NearbyRestaurantFacade {
    private final LocationService locations;
    private final NearbyRestaurantService restaurants;

    public NearbyRestaurantsResponseDto search(Long memberId, Double radiusKm, int page, int size) {
        return restaurants.search(locations.getDeliveryLocation(memberId), radiusKm, page, size);
    }
}
