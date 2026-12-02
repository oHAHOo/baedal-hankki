package com.example.baedalhankki.restaurant.service;

import com.example.baedalhankki.global.exception.ApiException;
import com.example.baedalhankki.global.exception.ErrorCode;
import com.example.baedalhankki.location.entity.GeoPoint;
import com.example.baedalhankki.restaurant.dto.NearbyRestaurantsResponseDto;
import com.example.baedalhankki.restaurant.repository.NearbyRestaurantRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class NearbyRestaurantService {
    private static final double MIN_RADIUS_KM = 0.1;
    private static final double MAX_RADIUS_KM = 20;
    private final NearbyRestaurantRepository restaurants;
    private final double defaultRadiusKm;

    public NearbyRestaurantService(NearbyRestaurantRepository restaurants,
            @Value("${app.location.default-radius-km:5}") double defaultRadiusKm) {
        if (!Double.isFinite(defaultRadiusKm) || defaultRadiusKm < MIN_RADIUS_KM || defaultRadiusKm > MAX_RADIUS_KM) {
            throw new IllegalArgumentException("Default restaurant radius must be between 0.1 and 20 km");
        }
        this.restaurants = restaurants;
        this.defaultRadiusKm = defaultRadiusKm;
    }

    public NearbyRestaurantsResponseDto search(GeoPoint center, Double requestedRadiusKm, int page, int size) {
        double radiusKm = requestedRadiusKm == null ? defaultRadiusKm : requestedRadiusKm;
        if (!Double.isFinite(radiusKm) || radiusKm < MIN_RADIUS_KM || radiusKm > MAX_RADIUS_KM
                || page < 0 || size < 1 || size > 100) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }
        var found = restaurants.search(center, radiusKm, page, size);
        boolean hasNext = found.size() > size;
        return new NearbyRestaurantsResponseDto(radiusKm, page, size, hasNext,
                hasNext ? found.subList(0, size) : found);
    }
}
