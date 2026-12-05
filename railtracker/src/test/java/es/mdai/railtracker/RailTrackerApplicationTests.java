package es.mdai.railtracker;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

// El test usa una base de datos en memoria para no crear ni modificar el
// fichero data/ de desarrollo al ejecutar ./mvnw package.
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:railtracker-test")
class RailTrackerApplicationTests {

	@Test
	void contextLoads() {
	}

}
