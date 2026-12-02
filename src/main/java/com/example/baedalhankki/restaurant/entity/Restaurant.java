package com.example.baedalhankki.restaurant.entity;

import com.example.baedalhankki.global.exception.ErrorCode;

import com.example.baedalhankki.global.exception.ApiException;

import lombok.NoArgsConstructor;

import lombok.AccessLevel;

import lombok.Getter;

import com.example.baedalhankki.global.entity.BaseEntity;
import com.example.baedalhankki.member.entity.Member;
import com.example.baedalhankki.member.entity.MemberRole;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Index;
import com.example.baedalhankki.location.entity.GeoPoint;

@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "restaurant", indexes = @Index(name = "idx_restaurant_coordinates", columnList = "latitude,longitude"))
@Getter
public class Restaurant extends BaseEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false)
    private int deliveryFee;

    @Column(name = "owner_id", unique = true)
    private Long ownerId;

    @Column(length = 255)
    private String address;

    private Double latitude;
    private Double longitude;

    public void changeLocation(String address, GeoPoint point) {
        this.address = address;
        latitude = point.latitude();
        longitude = point.longitude();
    }

    public static Restaurant create(String name, int deliveryFee, Member owner) {
        if (deliveryFee < 0 || owner == null || owner.getId() == null
                || owner.getRole() != MemberRole.OWNER) {
            throw new ApiException(ErrorCode.INVALID_REQUEST);
        }
        Restaurant restaurant = new Restaurant();
        restaurant.ownerId = owner.getId();
        restaurant.name = name;
        restaurant.deliveryFee = deliveryFee;
        return restaurant;
    }

}
