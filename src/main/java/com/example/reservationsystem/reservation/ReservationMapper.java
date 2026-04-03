package com.example.reservationsystem.reservation;

import org.springframework.stereotype.Component;

@Component
public class ReservationMapper {

    public Reservation toReservation(
            ReservationEntity entity
    ) {
        return new Reservation(
                entity.getId(),
                entity.getUserId(),
                entity.getRoomId(),
                entity.getStartDate(),
                entity.getEndDate(),
                entity.getStatus()
        );
    }

    public ReservationEntity toEntity(
            Reservation reservation
    ) {
        return new ReservationEntity(
                reservation.id(),
                reservation.userId(),
                reservation.roomId(),
                reservation.startDate(),
                reservation.endDate(),
                reservation.status()
        );
    }
}
