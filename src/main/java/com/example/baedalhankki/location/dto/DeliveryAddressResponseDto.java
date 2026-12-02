package com.example.baedalhankki.location.dto;

import com.example.baedalhankki.member.entity.Member;

public record DeliveryAddressResponseDto(String address, String addressDetail) {
    public static DeliveryAddressResponseDto from(Member member) {
        return new DeliveryAddressResponseDto(member.getDeliveryAddress(), member.getDeliveryAddressDetail());
    }
}
