package com.mkowalik.rentcar.controllers;

import static org.hamcrest.Matchers.endsWith;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.mkowalik.rentcar.dto.AvailableCarsRequest;
import com.mkowalik.rentcar.dto.AvailableCarsResponse;
import com.mkowalik.rentcar.dto.CarSummary;
import com.mkowalik.rentcar.dto.ReservationRequest;
import com.mkowalik.rentcar.dto.ReservationResponse;
import com.mkowalik.rentcar.model.CarType;
import com.mkowalik.rentcar.rental.RentalService;
import com.mkowalik.rentcar.util.exceptions.IllegalTimeException;
import com.mkowalik.rentcar.util.exceptions.NoCarAvailableException;
import com.mkowalik.rentcar.util.exceptions.ObjectNotFoundException;

/**
 * Web layer only: request binding, validation, status codes and the JSON shape.
 * RentalService is a mock, so the business rules are not tested here
 * (RentalServiceTest covers them); this checks that each outcome of the service
 * reaches the client with the right HTTP status via GlobalExceptionHandler.
 */
@WebMvcTest(ReservationController.class)
class ReservationControllerTest {

    private static final LocalDateTime START = LocalDateTime.of(2030, 1, 2, 10, 0);

    private static final String VALID_BODY = """
        {"customerId":1,"type":"SUV","startTime":"2030-01-02T10:00:00","days":3}
        """;

    @Autowired
    MockMvc mockMvc;

    @MockitoBean
    RentalService rentalService;

    // --- POST /api/reserve ---

    @Test
    void reserveReturns201WithLocationAndBody() throws Exception {
        when(rentalService.reserve(any(ReservationRequest.class)))
            .thenReturn(new ReservationResponse(7L, 1L, 4L, START, 3));

        mockMvc.perform(post("/api/reserve")
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY))
            .andExpect(status().isCreated())
            .andExpect(header().string("Location", endsWith("/api/reserve/7")))
            .andExpect(jsonPath("$.id").value(7))
            .andExpect(jsonPath("$.carId").value(4))
            .andExpect(jsonPath("$.startTime").value("2030-01-02T10:00:00"))
            .andExpect(jsonPath("$.days").value(3));

        verify(rentalService).reserve(new ReservationRequest(1L, CarType.SUV, START, 3));
    }

    @Test
    void reserveReturns400WhenDaysIsNotPositive() throws Exception {
        mockMvc.perform(post("/api/reserve")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"customerId":1,"type":"SUV","startTime":"2030-01-02T10:00:00","days":0}
                    """))
            .andExpect(status().isBadRequest());

        verify(rentalService, never()).reserve(any());
    }

    @Test
    void reserveReturns400WhenTypeIsMissing() throws Exception {
        mockMvc.perform(post("/api/reserve")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"customerId":1,"startTime":"2030-01-02T10:00:00","days":3}
                    """))
            .andExpect(status().isBadRequest());

        verify(rentalService, never()).reserve(any());
    }

    @Test
    void reserveReturns400ForUnknownCarType() throws Exception {
        mockMvc.perform(post("/api/reserve")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"customerId":1,"type":"TRUCK","startTime":"2030-01-02T10:00:00","days":3}
                    """))
            .andExpect(status().isBadRequest());

        verify(rentalService, never()).reserve(any());
    }

    @Test
    void reserveReturns400WhenStartIsInThePast() throws Exception {
        when(rentalService.reserve(any())).thenThrow(new IllegalTimeException());

        mockMvc.perform(post("/api/reserve")
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.detail").value("Reservation cannot start in the past"));
    }

    @Test
    void reserveReturns404ForUnknownCustomer() throws Exception {
        when(rentalService.reserve(any())).thenThrow(new ObjectNotFoundException("Customer", 1L));

        mockMvc.perform(post("/api/reserve")
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY))
            .andExpect(status().isNotFound())
            .andExpect(jsonPath("$.detail").value("Object of class: Customer, with id: 1 couldn't be found"));
    }

    @Test
    void reserveReturns409WhenNoCarIsAvailable() throws Exception {
        when(rentalService.reserve(any())).thenThrow(new NoCarAvailableException());

        mockMvc.perform(post("/api/reserve")
                .contentType(MediaType.APPLICATION_JSON)
                .content(VALID_BODY))
            .andExpect(status().isConflict())
            .andExpect(jsonPath("$.detail").value("No car is available"));
    }

    // --- GET /api/cars/available ---

    @Test
    void availableReturns200WithCars() throws Exception {
        when(rentalService.findAvailableCarByType(any()))
            .thenReturn(new AvailableCarsResponse(CarType.SUV, List.of(new CarSummary(4L), new CarSummary(5L))));

        mockMvc.perform(get("/api/cars/available")
                .param("type", "SUV")
                .param("startTime", "2030-01-02T10:00:00")
                .param("days", "3"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.type").value("SUV"))
            .andExpect(jsonPath("$.cars", hasSize(2)))
            .andExpect(jsonPath("$.cars[0].carId").value(4));

        verify(rentalService).findAvailableCarByType(new AvailableCarsRequest(CarType.SUV, START, 3));
    }

    @Test
    void availableReturns400WhenDaysIsNotPositive() throws Exception {
        mockMvc.perform(get("/api/cars/available")
                .param("type", "SUV")
                .param("startTime", "2030-01-02T10:00:00")
                .param("days", "0"))
            .andExpect(status().isBadRequest());

        verify(rentalService, never()).findAvailableCarByType(any());
    }

    @Test
    void availableReturns400WhenStartIsMissing() throws Exception {
        mockMvc.perform(get("/api/cars/available")
                .param("type", "SUV")
                .param("days", "3"))
            .andExpect(status().isBadRequest());

        verify(rentalService, never()).findAvailableCarByType(any());
    }

    @Test
    void availableReturns400ForUnknownCarType() throws Exception {
        mockMvc.perform(get("/api/cars/available")
                .param("type", "TRUCK")
                .param("startTime", "2030-01-02T10:00:00")
                .param("days", "3"))
            .andExpect(status().isBadRequest());

        verify(rentalService, never()).findAvailableCarByType(any());
    }
}
