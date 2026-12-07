package com.thorben.janssen.spring.ai.workshop.test;

import com.thorben.janssen.spring.ai.workshop.test.service.ChatService;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springaicommunity.decision.judge.DecisionEvaluator;
import org.springaicommunity.decision.judge.DecisionFinding;
import org.springaicommunity.decision.judge.DecisionJudge;
import org.springaicommunity.decision.judge.DecisionVerdict;
import org.springframework.ai.decision.DecisionModel;
import org.springframework.ai.decision.answer.YesNoAnswer;
import org.springframework.ai.decision.question.YesNoQuestion;
import org.springframework.ai.document.Document;
import org.springframework.ai.evaluation.EvaluationRequest;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.List;
import java.util.stream.Collectors;

@SpringBootTest
class SpringAiTests {

    private static final Logger logger = LoggerFactory.getLogger(SpringAiTests.class);

    @Autowired
    private ChatService chatService;

    @Autowired
    private DecisionModel decisionModel;

	@Test
	void testRelevancyAndGroundedness() {
        var question = "Wie schwer ist eine Tonne? Verzichte auf weitere Erläuterungen zu anderen Gewichtseinheiten.";
        var response = chatService.chat(question).collect(Collectors.joining()).block();
        logger.info("LLM Antwort: "+response);

        var judge = DecisionJudge.builder(decisionModel)
                .failOnError(true)
                .yesNo("is_relevant", YesNoQuestion.builder()
                        .text("Beantwortet `assistant_answer` die `user_question`?")
                        .whenYes("Die Antwort bezieht sich auf die Frage und enthält relevante Informationen.")
                        .whenNo("Die Antwort bezieht sich nicht auf die Frage oder enthält keine relevanten Informationen.")
                        .build(), 0.7d)
                .yesNo("is_grounded", YesNoQuestion.builder()
                        .text("Ist jede Aussage in `assistant_answer` durch `supporting_context` belegt?")
                        .whenYes("Jede Aussage in der Antwort ist im Kontext enthalten.")
                        .whenNo("Die Antwort behauptet etwas, das nicht im Kontext steht oder im Widerspruch dazu steht.")
                        .build(), 0.7d)
                .build();
        var evaluator = new DecisionEvaluator(judge);
        var documents = List.of(
                new Document("Eine metrische Tonne wiegt 1000kg.")
        );
        var evalRequest = new EvaluationRequest(question, documents, response);
        var evalResponse = evaluator.evaluate(evalRequest);

        logger.info("Pass: {}, Score: {}, Findings: {}, Feedback: {}", evalResponse.isPass(), evalResponse.getScore(),
                evalResponse.getMetadata().get(DecisionEvaluator.FINDINGS_METADATA_KEY), evalResponse.getFeedback());

        var verdict = (DecisionVerdict) evalResponse.getMetadata().get(DecisionEvaluator.VERDICT_METADATA_KEY);
        for (DecisionFinding finding : verdict.findings()) {
            var probability = finding.answer() instanceof YesNoAnswer yesNo ? yesNo.getProbability() : null;
            logger.info("Finding {}: {}, Wahrscheinlichkeit für Ja: {}, detail: {}", finding.name(), finding.outcome(),
                    probability, finding.detail());
        }

        Assertions.assertTrue(evalResponse.isPass());
	}
}
