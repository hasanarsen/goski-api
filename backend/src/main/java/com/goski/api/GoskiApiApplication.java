package com.goski.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class GoskiApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(GoskiApiApplication.class, args);
	}

}
