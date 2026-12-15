package com.thorben.janssen.spring.ai.agents.product;

import org.springframework.ai.session.InMemorySessionRepository;
import org.springframework.ai.session.SessionRepository;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class SpringAiProductAdvisorAgentApplication {

    public static void main(String[] args) {
        SpringApplication.run(SpringAiProductAdvisorAgentApplication.class, args);
    }

    // Die Sessions gehen beim Neustart verloren. Für den produktiven Einsatz eignet sich z.B. das JDBC-Repository aus Kapitel 8.
    @Bean
    SessionRepository sessionRepository() {
        return InMemorySessionRepository.builder().build();
    }

}
