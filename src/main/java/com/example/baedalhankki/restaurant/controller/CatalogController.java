package com.example.baedalhankki.restaurant.controller;

import lombok.RequiredArgsConstructor;

import com.example.baedalhankki.restaurant.dto.MenusResponseDto;
import com.example.baedalhankki.restaurant.dto.RestaurantResponseDto;
import com.example.baedalhankki.restaurant.service.CatalogService;
import com.example.baedalhankki.restaurant.facade.NearbyRestaurantFacade;
import com.example.baedalhankki.restaurant.dto.NearbyRestaurantsResponseDto;
import com.example.baedalhankki.global.security.AuthMember;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.RequestParam;

import org.springframework.http.ResponseEntity;

import jakarta.validation.constraints.Positive;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/restaurants")
@RequiredArgsConstructor
public class CatalogController {
    private final CatalogService catalogService;
    private final NearbyRestaurantFacade nearby;

    @GetMapping
    public ResponseEntity<NearbyRestaurantsResponseDto> getNearbyRestaurants(@AuthenticationPrincipal AuthMember member,
            @RequestParam(required = false) Double radiusKm, @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(nearby.search(member.memberId(), radiusKm, page, size));
    }

    @GetMapping("/{id}")
    public ResponseEntity<RestaurantResponseDto> getRestaurant(@PathVariable @Positive Long id) {
        return ResponseEntity.ok(catalogService.getRestaurant(id));
    }

    @GetMapping("/{id}/menus")
    public ResponseEntity<MenusResponseDto> getMenus(@PathVariable @Positive Long id) {
        return ResponseEntity.ok(catalogService.getMenus(id));
    }
}
