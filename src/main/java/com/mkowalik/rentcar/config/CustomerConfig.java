package com.mkowalik.rentcar.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.mkowalik.rentcar.model.Customer;
import com.mkowalik.rentcar.repository.CustomerRepository;

@Configuration
@EnableConfigurationProperties(CustomerProperties.class)
public class CustomerConfig {
    @Bean
    public ApplicationRunner customerDataLoader(CustomerProperties customerProperties, CustomerRepository customerRepository) {
        return args -> {
            if (customerRepository.count() > 0) {
                return;
            }
            List<Customer> seeded = new ArrayList<>();
            for (String name : customerProperties.names()) {
                Customer customer = new Customer();
                customer.setName(name);
                seeded.add(customer);
            }
            customerRepository.saveAll(seeded);
        };
    }
}
