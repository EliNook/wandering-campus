package com.gzus.wandering_campus;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class WanderingCampusApplication {

	public static void main(String[] args) {
		SpringApplication.run(WanderingCampusApplication.class, args);
	}

}
