package com.nilesh.cspm_scanner;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class CspmScannerApplication {

	public static void main(String[] args) {
		SpringApplication.run(CspmScannerApplication.class, args);
	}

}
 