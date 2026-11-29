package com.mkowalik.rentcar.dto;

import java.time.LocalDateTime;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record ReservationRequest(    
    @NotBlank Long customerId,
    @NotBlank Long carId,
    @NotBlank LocalDateTime date,
    @Email int days)
{}
