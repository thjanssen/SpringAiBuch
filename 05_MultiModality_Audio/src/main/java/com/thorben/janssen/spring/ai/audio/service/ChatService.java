package com.thorben.janssen.spring.ai.audio.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;

import org.springframework.ai.audio.transcription.AudioTranscriptionPrompt;
import org.springframework.ai.audio.transcription.TranscriptionModel;
import org.springframework.ai.audio.tts.DefaultTextToSpeechOptions;
import org.springframework.ai.audio.tts.TextToSpeechModel;
import org.springframework.ai.audio.tts.TextToSpeechPrompt;
import org.springframework.core.io.FileSystemResource;
import org.springframework.stereotype.Service;

@Service
public class ChatService {

    private final TextToSpeechModel speechModel;
    private final TranscriptionModel transcriptionModel;

    public ChatService(TextToSpeechModel speechModel, TranscriptionModel transcriptionModel) {
        this.speechModel = speechModel;
        this.transcriptionModel = transcriptionModel;
    }

    public AiResponse chat(String message) {
        // TextToSpeechModel liest die Nachricht vor
        var speechPrompt = new TextToSpeechPrompt(message,
                DefaultTextToSpeechOptions.builder()
                        .voice("shimmer")
                        .format("mp3")
                        .build());
        byte[] audio = speechModel.call(speechPrompt).getResult().getOutput();

        try {
             Files.write(
                    Paths.get("audio.mp3"),
                    audio
            );
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        var audioResource = new FileSystemResource("audio.mp3");

        // TranscriptionModel transkribiert das Audio
        var transcriptionPrompt = new AudioTranscriptionPrompt(audioResource);
        var transcription = transcriptionModel.call(transcriptionPrompt).getResult().getOutput();

        return new AiResponse(transcription, null, audio);
    }
}
