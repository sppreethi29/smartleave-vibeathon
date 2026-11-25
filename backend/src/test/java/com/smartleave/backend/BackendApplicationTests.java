package com.smartleave.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

@SpringBootTest(properties = {
		"spring.datasource.url=jdbc:h2:mem:smartleave_test;DB_CLOSE_DELAY=-1",
		"spring.datasource.driver-class-name=org.h2.Driver",
		"spring.datasource.username=sa",
		"spring.datasource.password=",
		"spring.jpa.hibernate.ddl-auto=create-drop",
		"smartleave.seed.enabled=false"
})
@ActiveProfiles("test")
class BackendApplicationTests {

	@DynamicPropertySource
	static void configureJwtSecret(DynamicPropertyRegistry registry) {
		TestJwtSecret.register(registry);
	}

	@Test
	void contextLoads() {
	}

}
