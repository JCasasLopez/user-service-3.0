package dev.jcasaslopez.user;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ClassroomUserServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(ClassroomUserServiceApplication.class, args);
	}

}
