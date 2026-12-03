package com.mkowalik.rentcar.util;

import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.mkowalik.rentcar.util.exceptions.IllegalTimeException;
import com.mkowalik.rentcar.util.exceptions.NoCarAvailableException;
import com.mkowalik.rentcar.util.exceptions.ObjectNotFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(ObjectNotFoundException.class)
    ProblemDetail notFound(ObjectNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(404), e.getMessage());
    }

    @ExceptionHandler(NoCarAvailableException.class)
    ProblemDetail notFound(NoCarAvailableException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(409), e.getMessage());
    }

    @ExceptionHandler(IllegalTimeException.class)
    ProblemDetail badRequest(IllegalTimeException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatusCode.valueOf(400), e.getMessage());
}
}
