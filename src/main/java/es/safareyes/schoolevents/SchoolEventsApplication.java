package es.safareyes.schoolevents;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@EnableJpaAuditing
@SpringBootApplication
public class SchoolEventsApplication {

    public static void main(String[] args) {
        SpringApplication.run(SchoolEventsApplication.class, args);
    }

}
