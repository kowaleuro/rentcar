package com.mkowalik.rentcar.rental;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.springframework.data.crossstore.ChangeSetPersister.NotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.mkowalik.rentcar.dto.AvailableCarsRequest;
import com.mkowalik.rentcar.dto.AvailableCarsResponse;
import com.mkowalik.rentcar.dto.ReservationRequest;
import com.mkowalik.rentcar.dto.ReservationResponse;
import com.mkowalik.rentcar.model.Car;
import com.mkowalik.rentcar.model.Customer;
import com.mkowalik.rentcar.model.Reservation;
import com.mkowalik.rentcar.repository.CarRepository;
import com.mkowalik.rentcar.repository.CustomerRepository;
import com.mkowalik.rentcar.repository.ReservationRepository;
import com.mkowalik.rentcar.util.exceptions.NoCarAvailableException;
import com.mkowalik.rentcar.util.exceptions.ObjectNotFoundException;
import com.mkowalik.rentcar.maper.ReservationMapper;

@Service
public class RentalService {
    private final CarLockRegistry carLockRegistry;
    private final CarRepository carRepository;
    private final CustomerRepository customerRepository;
    private final ReservationRepository reservationRepository;
    private final Clock clock;
    
    public RentalService(
        CarRepository carRepository,
        CustomerRepository customerRepository,
        ReservationRepository reservationRepository,
        Clock clock,
        CarLockRegistry carLockRegistry
    ){
        this.carRepository = carRepository;
        this.customerRepository = customerRepository;
        this.reservationRepository = reservationRepository;
        this.clock = clock;
        this.carLockRegistry = carLockRegistry;
    }

    @Transactional
    public ReservationResponse reserve(ReservationRequest request) throws NotFoundException{
        checkIfTimeValid(request.startTime());
        
        List<Car> cars = carRepository.findByType(request.type());  

        Customer customer = customerRepository.findById(request.customerId())
            .orElseThrow(() -> new ObjectNotFoundException(
                Customer.class.getSimpleName(), request.customerId()));
        
        for (Car car : cars) {
            boolean isReserved = reservationRepository.existsByCarAndEndTimeAfterAndStarTimeBefore(
                car,
                request.startTime(),
                request.startTime().plusDays(request.days())
            );
            if (!isReserved){
                Reservation reservation = new Reservation(
                    customer,
                    car,
                    request.startTime(),
                    request.days()
                );
                reservationRepository.save(reservation);
                return ReservationMapper.toResponseReservation(reservation);
            }
        }
        throw new NoCarAvailableException();
    }

    @Transactional(readOnly = true)
    public AvailableCarsResponse findAvailableCarByType(AvailableCarsRequest request){
        List<Car> cars = carRepository.findByType(request.type());

        ArrayList<Car> availableCars = new ArrayList<>();
        // For each car check if there exists a reservation that has a (ENDTIME < startTime && endtime < STARTIME )
        for (Car car : cars) {
            boolean isReserved = reservationRepository.existsByCarAndEndTimeAfterAndStarTimeBefore(
                car,
                request.starTime(),
                request.starTime().plusDays(request.days())
            );
            if (!isReserved){
                availableCars.add(car);
            }
        }
        return AvailableCarsResponse.of(request.type(), availableCars);
    }

    private void checkIfTimeValid(LocalDateTime time){
        LocalDateTime now = LocalDateTime.now(clock);
        if (time.isBefore(now)){
            throw new IllegalArgumentException("Reservation cannot start in the past");
        }
    }
}
