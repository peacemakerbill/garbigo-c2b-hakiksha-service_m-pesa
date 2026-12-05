package com.garbigo.c2b_hakikisha;

import com.garbigo.c2b_hakikisha.settings.RuntimeSettingsBootListener;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class GarbigoC2bHakikshaServiceMPesaApplication {

	public static void main(String[] args) {
		SpringApplication application = new SpringApplication(GarbigoC2bHakikshaServiceMPesaApplication.class);
		// Puts the settings saved from the admin dashboard in front of .env before any bean is built.
		application.addListeners(new RuntimeSettingsBootListener());
		application.run(args);
	}

}
