package com.example.reservationsystem.reservation.availability;

public record CheckAvailabilityResponse(
        String message,
        AvailabilityStatus status
) {

}
