package com.mkowalik.rentcar.rental;

public class NoCarAvailableException extends RuntimeException{

    public NoCarAvailableException() {
        super("No car is available");
    }
}
