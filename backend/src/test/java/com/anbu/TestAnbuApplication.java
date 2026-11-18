package com.anbu;

import org.springframework.boot.SpringApplication;

public class TestAnbuApplication {

	public static void main(String[] args) {
		SpringApplication.from(AnbuApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
