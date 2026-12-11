package com.thorben.janssen.spring.ai.workshop.test;

import org.slf4j.LoggerFactory;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.containers.DockerModelRunnerContainer;
import org.testcontainers.containers.output.Slf4jLogConsumer;
import org.testcontainers.ollama.OllamaContainer;
import org.testcontainers.utility.DockerImageName;

import java.io.IOException;

@TestConfiguration(proxyBeanMethods = false)
public class TestcontainersConfiguration {

    @Bean
    OllamaContainer bespokeContainer() throws IOException, InterruptedException {
        Slf4jLogConsumer logConsumer = new Slf4jLogConsumer(LoggerFactory.getLogger(TestcontainersConfiguration.class));

        // Startet ein Image mit Ollama ohne installiertes Modell
        var ollamaContainer = new OllamaContainer("ollama/ollama");
        ollamaContainer.withLogConsumer(logConsumer);
        ollamaContainer.start();
        // Installiert das bespoke-minicheck innerhalb des Containers
        var result = ollamaContainer.execInContainer("ollama", "pull", "bespoke-minicheck");
        // Optional: Erstellt ein wiederverwendbares Image dieses Containers
        if (result.getExitCode() != 0) {
            throw new IOException("Download des Models 'bespoke-minicheck' fehlgeschlagen: " + result.getStderr());
        }
        ollamaContainer.commitToImage("ollama/bespoke-minicheck");


        // // Startet ein vorher erstelltes Image mit Ollama und bespoke-minicheck
        // var ollamaContainer = new OllamaContainer(DockerImageName.parse("ollama/bespoke-minicheck").asCompatibleSubstituteFor("ollama/ollama"));
        // ollamaContainer.start();

        return ollamaContainer;
    }

    // Dieser Container stellt das von der Anwendung verwendete ChatModel bereit.
    @Bean
    @ServiceConnection
    OllamaContainer qwenContainer() 
            // throws UnsupportedOperationException, IOException, InterruptedException 
            {
        // Slf4jLogConsumer logConsumer = new Slf4jLogConsumer(LoggerFactory.getLogger(TestcontainersConfiguration.class));

        // Startet ein Image mit Ollama ohne installiertes Modell
        // var ollamaContainer = new OllamaContainer("ollama/ollama");
        // ollamaContainer.withLogConsumer(logConsumer);
        // ollamaContainer.start();
        // // Installiert das qwen3 Modell innerhalb des Containers
        // var result = ollamaContainer.execInContainer("ollama", "pull", "qwen3:4b");
        // // Optional: Erstellt ein wiederverwendbares Image dieses Containers
        // if (result.getExitCode() != 0) {
        //     throw new IOException("Download des Models 'qwen3:4b' fehlgeschlagen: " + result.getStderr());
        // }
        // ollamaContainer.commitToImage("ollama/qwen3");

        // Startet ein vorher erstelltes Image mit Ollama und qwen3
        var ollamaContainer = new OllamaContainer(DockerImageName.parse("ollama/qwen3").asCompatibleSubstituteFor("ollama/ollama"));
        ollamaContainer.start();

        return ollamaContainer;
    }
}
