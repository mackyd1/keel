package com.mackyd1.keel;

import org.springframework.boot.SpringApplication;

public class TestKeelApplication {

	public static void main(String[] args) {
		SpringApplication.from(KeelApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
