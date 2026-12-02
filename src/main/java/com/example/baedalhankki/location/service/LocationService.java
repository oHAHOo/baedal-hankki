package com.example.baedalhankki.location.service;

import com.example.baedalhankki.global.exception.ApiException;
import com.example.baedalhankki.global.exception.ErrorCode;
import com.example.baedalhankki.location.client.GeocodedAddress;
import com.example.baedalhankki.location.dto.DeliveryAddressResponseDto;
import com.example.baedalhankki.location.dto.RestaurantLocationResponseDto;
import com.example.baedalhankki.location.entity.GeoPoint;
import com.example.baedalhankki.member.entity.Member;
import com.example.baedalhankki.member.entity.MemberRole;
import com.example.baedalhankki.member.repository.MemberRepository;
import com.example.baedalhankki.restaurant.repository.RestaurantRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class LocationService {
    private final MemberRepository members;
    private final RestaurantRepository restaurants;

    public void checkCustomer(Long memberId) {
        customer(memberId);
    }

    public DeliveryAddressResponseDto getDeliveryAddress(Long memberId) {
        Member member = customer(memberId);
        member.deliveryLocation();
        return DeliveryAddressResponseDto.from(member);
    }

    public GeoPoint getDeliveryLocation(Long memberId) {
        return customer(memberId).deliveryLocation();
    }

    @Transactional
    public DeliveryAddressResponseDto saveDeliveryAddress(Long memberId, GeocodedAddress address, String detail) {
        Member member = members.findForOrderCreation(memberId)
                .orElseThrow(() -> new ApiException(ErrorCode.UNAUTHENTICATED));
        member.changeDeliveryAddress(address.address(), detail == null ? "" : detail.strip(), address.point());
        return DeliveryAddressResponseDto.from(member);
    }

    public Long ownerRestaurantId(Long ownerId) {
        return restaurants.findByOwnerId(ownerId).orElseThrow(() -> new ApiException(ErrorCode.RESTAURANT_NOT_FOUND)).getId();
    }

    public void checkRestaurant(Long restaurantId, Long ownerId) {
        var restaurant = restaurants.findById(restaurantId)
                .orElseThrow(() -> new ApiException(ErrorCode.RESTAURANT_NOT_FOUND));
        if (ownerId != null && !ownerId.equals(restaurant.getOwnerId())) {
            throw new ApiException(ErrorCode.RESTAURANT_NOT_FOUND);
        }
    }

    @Transactional
    public RestaurantLocationResponseDto saveRestaurantLocation(Long restaurantId, Long ownerId, GeocodedAddress address) {
        var restaurant = restaurants.findById(restaurantId)
                .orElseThrow(() -> new ApiException(ErrorCode.RESTAURANT_NOT_FOUND));
        if (ownerId != null && !ownerId.equals(restaurant.getOwnerId())) {
            throw new ApiException(ErrorCode.RESTAURANT_NOT_FOUND);
        }
        restaurant.changeLocation(address.address(), address.point());
        return RestaurantLocationResponseDto.from(restaurant);
    }

    private Member customer(Long id) {
        Member member = members.findById(id).orElseThrow(() -> new ApiException(ErrorCode.UNAUTHENTICATED));
        if (member.getRole() != MemberRole.CUSTOMER) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        return member;
    }
}
