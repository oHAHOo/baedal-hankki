package com.example.baedalhankki.location.facade;

import com.example.baedalhankki.location.client.AddressGeocoder;
import com.example.baedalhankki.location.dto.DeliveryAddressRequestDto;
import com.example.baedalhankki.location.dto.DeliveryAddressResponseDto;
import com.example.baedalhankki.location.dto.RestaurantLocationResponseDto;
import com.example.baedalhankki.location.service.LocationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class LocationFacade {
    private final AddressGeocoder geocoder;
    private final LocationService locations;

    public DeliveryAddressResponseDto changeDeliveryAddress(Long memberId, DeliveryAddressRequestDto request) {
        locations.checkCustomer(memberId);
        var address = geocoder.geocode(request.address().strip());
        return locations.saveDeliveryAddress(memberId, address, request.addressDetail());
    }

    public RestaurantLocationResponseDto changeOwnerLocation(Long ownerId, String address) {
        Long id = locations.ownerRestaurantId(ownerId);
        return changeRestaurantLocation(id, ownerId, address);
    }

    public RestaurantLocationResponseDto changeRestaurantLocation(Long id, Long ownerId, String address) {
        locations.checkRestaurant(id, ownerId);
        var location = geocoder.geocode(address.strip());
        return locations.saveRestaurantLocation(id, ownerId, location);
    }
}
