package com.mkowalik.rentcar.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.mkowalik.rentcar.model.Customer;

public interface CustomerRepository extends JpaRepository<Customer, Long>{
    
}
