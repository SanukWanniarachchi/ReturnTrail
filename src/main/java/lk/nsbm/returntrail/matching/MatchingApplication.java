package lk.nsbm.returntrail.matching;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import lk.nsbm.returntrail.matching.config.GeminiConfig;

@SpringBootApplication
@EnableConfigurationProperties(GeminiConfig.class)
public class MatchingApplication {
    public static void main(String[] args) { SpringApplication.run(MatchingApplication.class, args); }
}
