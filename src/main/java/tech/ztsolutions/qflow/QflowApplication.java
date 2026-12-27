package tech.ztsolutions.qflow;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class QflowApplication {

	public static void main(String[] args) {
		SpringApplication.run(QflowApplication.class, args);
	}

}
