package com.example.baedalhankki.member.entity;

import lombok.AccessLevel;
import lombok.Getter;

import com.example.baedalhankki.global.entity.BaseEntity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.NoArgsConstructor;
import com.example.baedalhankki.location.entity.GeoPoint;
import com.example.baedalhankki.global.exception.ApiException;
import com.example.baedalhankki.global.exception.ErrorCode;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String loginId;

    @Column(nullable = false)
    private String passwordHash;

    @Column(nullable = false, length = 100)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private MemberRole role;

    @Column(length = 255)
    private String deliveryAddress;

    @Column(length = 255)
    private String deliveryAddressDetail;

    private Double deliveryLatitude;
    private Double deliveryLongitude;

    public void changeDeliveryAddress(String address, String detail, GeoPoint point) {
        if (role != MemberRole.CUSTOMER) {
            throw new ApiException(ErrorCode.FORBIDDEN);
        }
        deliveryAddress = address;
        deliveryAddressDetail = detail;
        deliveryLatitude = point.latitude();
        deliveryLongitude = point.longitude();
    }

    public GeoPoint deliveryLocation() {
        if (deliveryLatitude == null || deliveryLongitude == null) {
            throw new ApiException(ErrorCode.DELIVERY_ADDRESS_REQUIRED);
        }
        return new GeoPoint(deliveryLatitude, deliveryLongitude);
    }

    public static Member create(String loginId, String passwordHash, String name, MemberRole role) {
        Member member = new Member();
        member.loginId = loginId;
        member.passwordHash = passwordHash;
        member.name = name;
        member.role = role;
        return member;
    }

}
