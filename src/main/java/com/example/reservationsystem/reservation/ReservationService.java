package com.example.reservationsystem.reservation;

import com.example.reservationsystem.reservation.availability.ReservationAvailabilityService;
import jakarta.persistence.EntityNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
public class ReservationService {

    private static final Logger log = LoggerFactory.getLogger(ReservationService.class);
    private final ReservationRepository repository;
    private final ReservationMapper mapper;
    private final ReservationAvailabilityService availabilityService;

    public ReservationService(ReservationRepository repository, ReservationMapper mapper, ReservationAvailabilityService availabilityService) {
        this.repository = repository;
        this.mapper = mapper;
        this.availabilityService = availabilityService;
    }

    public Reservation getReservationById(Long id) {
        ReservationEntity entity = repository.findById(id)
                .orElseThrow(() ->
                        new EntityNotFoundException(
                                "Reservation not found by id = " + id));
        return mapper.toReservation(entity);
    }

    public List<Reservation> searchAllByFilter(
            ReservationSearchFilter filter
    ) {
        int pageSize = filter.pageSize() != null
                ? filter.pageSize() : 10;
        int pageNumber = filter.pageNumber() != null
                ? filter.pageNumber() : 0;

        var pageable = Pageable
                .ofSize(pageSize)
                .withPage(pageNumber);

        List<ReservationEntity> allEntities = repository.searchAllByFilter(
                filter.roomId(),
                filter.userId(),
                pageable
        );
        return allEntities.stream()
                .map(mapper::toReservation).toList();
    }


    public Reservation createReservation(
            Reservation reservationToCreate) {
        if (reservationToCreate.status() != null) {
            throw new IllegalArgumentException("Status should be empty");
        }
        if (!reservationToCreate.endDate().isAfter(reservationToCreate.startDate())) {
            throw new IllegalArgumentException("Start date should be earlier than end date");
        }
        var entityToSave = mapper.toEntity(reservationToCreate);
        entityToSave.setStatus(ReservationStatus.PENDING);

        var savedEntity = repository.save(entityToSave);
        return mapper.toReservation(savedEntity);
    }

    public Reservation updateReservation(
            Long id, Reservation reservationToUpdate) {
        var reservationEntity = repository.findById(id).orElseThrow(
                () -> new EntityNotFoundException(
                "Reservation not found by id = " + id));
        if (reservationEntity.getStatus() != ReservationStatus.PENDING) {
            throw new IllegalStateException("Cannot modify reservation: status = " + reservationEntity.getStatus());
        }
        if (!reservationEntity.getEndDate().isAfter(reservationEntity.getStartDate())) {
            throw new IllegalArgumentException("Start date should be earlier than end date");
        }
        var reservationToSave = mapper.toEntity(reservationToUpdate);
        reservationToSave.setId(id);
        reservationToSave.setStatus(ReservationStatus.PENDING);

        var updatedEntity = repository.save(reservationToSave);

        return mapper.toReservation(reservationEntity);
    }

    @Transactional
    public void cancelReservation(Long id) {
        var reservation = repository.findById(id).orElseThrow(
                () -> new EntityNotFoundException(
                        "Reservation not found by id = " + id));
        if (reservation.getStatus() == ReservationStatus.APPROVED) {
            throw new IllegalStateException(
                    "Cannot cancel reservation: status = " + reservation.getStatus());
        }
        if (reservation.getStatus() == ReservationStatus.CANCELLED) {
            throw new IllegalStateException(
                    "Cannot cancel reservation: status = " + reservation.getStatus());
        }
        repository.setStatus(id, ReservationStatus.CANCELLED);
        log.info("Successfully cancelled reservation with id = " + id);
    }

    public Reservation approveReservation(Long id) {
        var reservation = repository.findById(id).orElseThrow(
                () -> new EntityNotFoundException(
                        "Reservation not found by id = " + id));
        if (reservation.getStatus() != ReservationStatus.PENDING) {
            throw new IllegalStateException("Cannot approve reservation: status = " + reservation.getStatus());
        }
        var isAvailableToApprove = availabilityService.isReservationAvailable(
                reservation.getRoomId(),
                reservation.getStartDate(),
                reservation.getEndDate()
        );
        if (!isAvailableToApprove) {
            throw new IllegalStateException("Cannot approve reservation because of conflict");
        }
        reservation.setStatus(ReservationStatus.APPROVED);
        repository.save(reservation);
        return mapper.toReservation(reservation);
    }
}
