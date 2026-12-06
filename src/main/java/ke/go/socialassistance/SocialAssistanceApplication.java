package ke.go.socialassistance;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SocialAssistanceApplication {
    public static void main(String[] args) {
        SpringApplication.run(SocialAssistanceApplication.class, args);
    }
}
