package com.mkowalik.rentcar.util.exceptions;

public class NoCarAvailableException extends RuntimeException{

    public NoCarAvailableException() {
        super("No car is available");
    }
}
