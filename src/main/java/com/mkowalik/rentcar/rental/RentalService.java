package com.mkowalik.rentcar.rental;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mkowalik.rentcar.dto.AvailableCarsRequest;
import com.mkowalik.rentcar.dto.AvailableCarsResponse;
import com.mkowalik.rentcar.dto.ReservationRequest;
import com.mkowalik.rentcar.dto.ReservationResponse;
import com.mkowalik.rentcar.mapper.ReservationMapper;
import com.mkowalik.rentcar.model.Car;
import com.mkowalik.rentcar.model.Customer;
import com.mkowalik.rentcar.model.Reservation;
import com.mkowalik.rentcar.repository.CarRepository;
import com.mkowalik.rentcar.repository.CustomerRepository;
import com.mkowalik.rentcar.repository.ReservationRepository;
import com.mkowalik.rentcar.util.exceptions.IllegalTimeException;
import com.mkowalik.rentcar.util.exceptions.NoCarAvailableException;
import com.mkowalik.rentcar.util.exceptions.ObjectNotFoundException;

@Service
public class RentalService {
    private final CarLockRegistry carLockRegistry;
    private final CarRepository carRepository;
    private final CustomerRepository customerRepository;
    private final Clock clock;
    private final RentalHandler rentalHandler;
    
    public RentalService(
        CarRepository carRepository,
        CustomerRepository customerRepository,
        ReservationRepository reservationRepository,
        Clock clock,
        CarLockRegistry carLockRegistry,
        RentalHandler rentalHandler
    ){
        this.carRepository = carRepository;
        this.customerRepository = customerRepository;
        this.clock = clock;
        this.carLockRegistry = carLockRegistry;
        this.rentalHandler = rentalHandler;
    }

    public ReservationResponse reserve(ReservationRequest request){
        checkIfTimeValid(request.startTime());
        
        List<Car> cars = carRepository.findByType(request.type());  

        Customer customer = customerRepository.findById(request.customerId())
            .orElseThrow(() -> new ObjectNotFoundException(
                Customer.class.getSimpleName(), request.customerId()));
        
        for (Car car : cars) {
            if (!carLockRegistry.tryLock(car.getId())) continue;
            try {
                Optional<Reservation> reservation = rentalHandler.writeIfAvailable(
                    customer,
                    car,
                    request.startTime(),
                    request.days()
                );
                if (reservation.isPresent()){
                    return ReservationMapper.toResponseReservation(reservation.get());
                }
                //if taken allow loop to try another car
            } finally {
                carLockRegistry.unlock(car.getId());
            }
        }
        throw new NoCarAvailableException();
    }

    @Transactional(readOnly = true)
    public AvailableCarsResponse findAvailableCarByType(AvailableCarsRequest request){
        List<Car> cars = carRepository.findByType(request.type());

        ArrayList<Car> availableCars = new ArrayList<>();
        // For each car check if there exists a reservation that has a (ENDTIME < startTime && endtime < STARTTIME )
        for (Car car : cars) {
            boolean isReserved = rentalHandler.isCarReserved(
                car,
                request.startTime(),
                request.days());
            if (!isReserved){
                availableCars.add(car);
            }
        }
        return AvailableCarsResponse.of(request.type(), availableCars);
    }

    private void checkIfTimeValid(LocalDateTime time){
        LocalDateTime now = LocalDateTime.now(clock);
        if (time.isBefore(now)){
            throw new IllegalTimeException();
        }
    }
}
