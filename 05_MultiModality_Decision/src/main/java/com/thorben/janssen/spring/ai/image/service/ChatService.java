package com.thorben.janssen.spring.ai.image.service;

import org.springframework.ai.decision.DecisionModel;
import org.springframework.ai.decision.DecisionPrompt;
import org.springframework.ai.decision.question.ChoiceQuestion;
import org.springframework.ai.decision.question.ScoreQuestion;
import org.springframework.ai.decision.question.YesNoQuestion;
import org.springframework.stereotype.Service;

import reactor.core.publisher.Flux;

@Service
public class ChatService {

    private final DecisionModel decisionModel;

    public ChatService(DecisionModel decisionModel) {
        this.decisionModel = decisionModel;
    }

    public Flux<String> chat(String message) {
        var mood = new String[]{"neugierig", "neutral", "frustriert"};
        var decisionPrompt = DecisionPrompt.builder()
                .text(message)
                .question("thema", YesNoQuestion.builder()
                        .text("Ist dies eine Frage zur Softwareentwicklung?")
                        .whenYes("Es ist eine Frage zu Themen der Softwareentwicklung, z.B. zu Java, dem Spring Framework oder Design Patterns.")
                        .whenNo("Es ist eine Frage zu einem beliebigen anderen Thema.")
                        .build()
                        )
                .question("framework", ChoiceQuestion.builder()
                        .text("Um welches Framework geht es in der Frage?")
                        .option("springBoot", "Es ist eine allgemeine Frage zu Spring Boot oder zum Erstellen von Anwendungen mit Spring.")
                        .option("springAI", "Es ist eine Frage zur Integration von LLMs in eine Spring-Anwendung.")
                        .option("springDataJpa", "Es ist eine Frage zum Lesen oder Speichern von Daten in einer relationalen Datenbank.")
                        .option("general", "Es ist eine Frage zu einem beliebigen anderen Thema aus dem Bereich der Softwareentwicklung.")
                        .build()
                        )
                .question("stimmung", ScoreQuestion.builder()
                        .text("Wie ist die Stimmung der Frage?")
                        .levels(mood)
                        .build()
                        )
                .build();

        var response = decisionModel.call(decisionPrompt);

        if (response.getYesNo("thema").isYes()) {
            return Flux.just(
                "Die Frage betrifft mit " + response.getYesNo("thema").getProbability() * 100 + "% Wahrscheinlichkeit die Softwareentwicklung. "
                + "Das betroffene Framework ist mit " + response.getChoice("framework").getProbability() * 100 + "% Wahrscheinlichkeit " + response.getChoice("framework").getValue() + ". "
                + "Die Stimmung der Frage hat den Wert " + response.getScore("stimmung").getValue() + ". Die wahrscheinlichste Stimmung ist " + mood[response.getScore("stimmung").getNearestLevel()] + ".");
        } else {
            return Flux.just(
                "Die Frage betrifft mit " + (1-response.getYesNo("thema").getProbability()) * 100 + "% Wahrscheinlichkeit ein beliebiges anderes Thema. "
                + "Die Stimmung der Frage hat den Wert " + response.getScore("stimmung").getValue() + ". Die wahrscheinlichste Stimmung ist " + mood[response.getScore("stimmung").getNearestLevel()] + ".");
        }    
    }
}
