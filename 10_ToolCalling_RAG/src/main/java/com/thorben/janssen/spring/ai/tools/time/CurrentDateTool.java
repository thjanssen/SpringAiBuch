package com.thorben.janssen.spring.ai.tools.time;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

import java.time.LocalDate;

@Component
public class CurrentDateTool {

    @Tool(description = "Erhalte das aktuelle Datum")
    public LocalDate getCurrentDate() {
        return LocalDate.now();
    }
}
