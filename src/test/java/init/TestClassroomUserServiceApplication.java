package init;

import org.springframework.boot.SpringApplication;

import dev.jcasaslopez.user.ClassroomUserServiceApplication;

public class TestClassroomUserServiceApplication {

	public static void main(String[] args) {
		SpringApplication.from(ClassroomUserServiceApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
