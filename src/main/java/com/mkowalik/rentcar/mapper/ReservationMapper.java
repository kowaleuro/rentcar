package com.mkowalik.rentcar.mapper;

import com.mkowalik.rentcar.dto.ReservationResponse;
import com.mkowalik.rentcar.model.Reservation;

public final class ReservationMapper {
    private ReservationMapper() {}

    public static ReservationResponse toResponseReservation(Reservation r) {
        return new ReservationResponse(
            r.getId(),
            r.getCustomer().getId(),
            r.getCar().getId(),
            r.getStartTime(),
            r.getDays()
        );
    }
}