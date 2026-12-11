package com.web.geosus;

import com.web.geosus.api.HTTPClient;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@RequiredArgsConstructor
@SpringBootApplication
public class GeoSusApplication {

    public static void main(String[] args) {
        SpringApplication.run(GeoSusApplication.class, args);
    }
}
