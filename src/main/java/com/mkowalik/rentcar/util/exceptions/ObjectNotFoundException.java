package com.mkowalik.rentcar.util.exceptions;

public class ObjectNotFoundException extends RuntimeException{
    public ObjectNotFoundException(String className, Long id) {
        super(String.format("Object of class: %s, with id: %s couldn't be found", className, id));
    }
}
