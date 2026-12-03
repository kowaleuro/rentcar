package com.mkowalik.rentcar.util.exceptions;

public class IllegalTimeException extends IllegalArgumentException{
    public IllegalTimeException() {
        super(String.format("Reservation cannot start in the past"));
    }
}
