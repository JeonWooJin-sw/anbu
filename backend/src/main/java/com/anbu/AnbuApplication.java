package com.anbu;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class AnbuApplication {

	public static void main(String[] args) {
		SpringApplication.run(AnbuApplication.class, args);
	}

}
