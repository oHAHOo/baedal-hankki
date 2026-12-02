package com.example.baedalhankki.location.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RestaurantLocationRequestDto(@NotBlank @Size(max = 255) String address) {
}
