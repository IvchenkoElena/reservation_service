package com.example.reservationsystem;

import jakarta.persistence.EntityNotFoundException;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);
    private final ReservationRepository repository;

    public ReservationService(ReservationRepository repository) {
        this.repository = repository;
    }

    public Reservation getReservationById(Long id) {
        ReservationEntity entity = repository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Reservation not found by id = " + id));
        return toReservation(entity);
    }

    public List<Reservation> getAllReservations() {
        List<ReservationEntity> allEntities = repository.findAll();
        return allEntities.stream()
                .map(this::toReservation).toList();
    }


    public Reservation createReservation(
            Reservation reservationToCreate) {
        if (reservationToCreate.id() != null) {
            throw new IllegalArgumentException("Id should be empty");
        }
        if (reservationToCreate.status() != null) {
            throw new IllegalArgumentException("Status should be empty");
        }
        var entityToSave = new ReservationEntity(
                null,
                reservationToCreate.userId(),
                reservationToCreate.roomId(),
                reservationToCreate.startDate(),
                reservationToCreate.endDate(),
                ReservationStatus.PENDING
        );
        var savedEntity = repository.save(entityToSave);
        return toReservation(savedEntity);
    }

    public @Nullable Reservation updateReservation(
            Long id, Reservation reservationToUpdate) {
        if (!repository.existsById(id)) {
            throw new EntityNotFoundException(
                    "Reservation not found by id = " + id);
        }
        var reservationEntity = repository.findById(id).orElseThrow(
                () -> new EntityNotFoundException(
                "Reservation not found by id = " + id));
        if (reservationEntity.getStatus() != ReservationStatus.PENDING) {
            throw new IllegalStateException("Cannot modify reservation: status = " + reservationEntity.getStatus());
        }
        reservationEntity.setUserId(reservationToUpdate.userId());
        reservationEntity.setRoomId(reservationToUpdate.roomId());
        reservationEntity.setStartDate(reservationToUpdate.startDate());
        reservationEntity.setEndDate(reservationToUpdate.endDate());

        repository.save(reservationEntity);
        return toReservation(reservationEntity);
    }

    @Transactional
    public void cancelReservation(Long id) {
        var reservation = repository.findById(id).orElseThrow(
                () -> new NoSuchElementException(
                        "Reservation not found by id = " + id));
        repository.setStatus(id, ReservationStatus.CANCELLED);
        log.info("Successfully cancelled reservation with id = " + id);
    }

    public @Nullable Reservation approveReservation(Long id) {
        var reservation = repository.findById(id).orElseThrow(
                () -> new NoSuchElementException(
                        "Reservation not found by id = " + id));
        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new IllegalStateException("Cannot approve reservation: status = " + reservation.getStatus());
        }
        var isConflict = isReservationConflict(reservation);
        if (isConflict) {
            throw new IllegalStateException("Cannot approve reservation because of conflict");
        }
        reservation.setStatus(ReservationStatus.APPROVED);
        repository.save(reservation);
        return toReservation(reservation);
    }

    private boolean isReservationConflict(ReservationEntity reservation) {
        return repository.findAll().stream()
                .filter(r -> !r.getId().equals(reservation.getId()))
                .filter(r -> r.getRoomId().equals(reservation.getRoomId()))
                .filter(r -> r.getStatus().equals(ReservationStatus.APPROVED))
                .anyMatch(r ->
                        r.getStartDate().isBefore(reservation.getEndDate())
                                && reservation.getStartDate().isBefore(r.getEndDate()));

    }
    private Reservation toReservation(ReservationEntity entity) {
        return new Reservation(
                entity.getId(),
                entity.getUserId(),
                entity.getRoomId(),
                entity.getStartDate(),
                entity.getEndDate(),
                entity.getStatus()
        );
    }
}
