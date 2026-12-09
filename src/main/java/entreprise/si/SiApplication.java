package entreprise.si;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@EnableJpaRepositories(basePackages = "entreprise.si.repository")
@SpringBootApplication
@EnableAsync
public class SiApplication {

	public static void main(String[] args) {
		SpringApplication.run(SiApplication.class, args);
	}

}
