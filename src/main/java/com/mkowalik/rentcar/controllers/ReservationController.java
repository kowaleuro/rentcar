package com.mkowalik.rentcar.controllers;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.mkowalik.rentcar.dto.AvailableCarsRequest;
import com.mkowalik.rentcar.dto.AvailableCarsResponse;
import com.mkowalik.rentcar.dto.ReservationRequest;
import com.mkowalik.rentcar.dto.ReservationResponse;
import com.mkowalik.rentcar.model.Reservation;
import com.mkowalik.rentcar.rental.RentalService;

import jakarta.validation.Valid;

import java.net.URI;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;



@RestController
@RequestMapping("/api")
public class ReservationController {
    private final RentalService rentalService;

    ReservationController(RentalService rentalService){
        this.rentalService = rentalService;
    }

    //--------- MAPPINGS ---------

    @PostMapping("/reserve")
    public ResponseEntity<ReservationResponse> reserve(@Valid @RequestBody ReservationRequest request) {
        ReservationResponse response = rentalService.reserve(request);
        URI location = ServletUriComponentsBuilder
        .fromCurrentRequest()
            .path("/{id}")
            .buildAndExpand(response.id())
            .toUri(); 
        
        return ResponseEntity.created(location).body(response);
    }

    @GetMapping("/cars/available")
    public AvailableCarsResponse getAvailable(@Valid AvailableCarsRequest param) {
        return rentalService.findAvailableCarByType(param);
    }
    

}
