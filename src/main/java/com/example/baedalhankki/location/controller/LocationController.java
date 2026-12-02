package com.example.baedalhankki.location.controller;

import com.example.baedalhankki.global.security.AuthMember;
import com.example.baedalhankki.location.dto.DeliveryAddressRequestDto;
import com.example.baedalhankki.location.dto.DeliveryAddressResponseDto;
import com.example.baedalhankki.location.dto.RestaurantLocationRequestDto;
import com.example.baedalhankki.location.dto.RestaurantLocationResponseDto;
import com.example.baedalhankki.location.facade.LocationFacade;
import com.example.baedalhankki.location.service.LocationService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequiredArgsConstructor
public class LocationController {
    private final LocationFacade facade;
    private final LocationService locations;

    @PutMapping("/api/members/me/delivery-address")
    public ResponseEntity<DeliveryAddressResponseDto> changeDeliveryAddress(@AuthenticationPrincipal AuthMember member,
            @Valid @RequestBody DeliveryAddressRequestDto request) {
        return ResponseEntity.ok(facade.changeDeliveryAddress(member.memberId(), request));
    }

    @GetMapping("/api/members/me/delivery-address")
    public ResponseEntity<DeliveryAddressResponseDto> getDeliveryAddress(@AuthenticationPrincipal AuthMember member) {
        return ResponseEntity.ok(locations.getDeliveryAddress(member.memberId()));
    }

    @PutMapping("/api/owner/restaurant/location")
    public ResponseEntity<RestaurantLocationResponseDto> changeOwnerLocation(@AuthenticationPrincipal AuthMember member,
            @Valid @RequestBody RestaurantLocationRequestDto request) {
        return ResponseEntity.ok(facade.changeOwnerLocation(member.memberId(), request.address()));
    }

    @PutMapping("/api/admin/restaurants/{id}/location")
    public ResponseEntity<RestaurantLocationResponseDto> changeRestaurantLocation(@PathVariable @Positive Long id,
            @Valid @RequestBody RestaurantLocationRequestDto request) {
        return ResponseEntity.ok(facade.changeRestaurantLocation(id, null, request.address()));
    }
}
