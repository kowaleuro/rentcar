package com.mkowalik.rentcar.config;

import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "rental.customers")
public record CustomerProperties(List<String> names) {

    public CustomerProperties {
        if (names == null) {
            throw new IllegalArgumentException("rental.customers.names must be configured");
        }
    }

}
