package ru.varino.supportagent.ai.guardrail;

import static dev.langchain4j.internal.ValidationUtils.ensureNotNull;
import static java.util.regex.Pattern.CASE_INSENSITIVE;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.guardrail.InputGuardrail;
import dev.langchain4j.guardrail.InputGuardrailResult;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Pattern;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PatternBasedPromptInjectionGuardrail implements InputGuardrail {

    private static final Logger LOGGER = LoggerFactory.getLogger(PatternBasedPromptInjectionGuardrail.class);

    private static final List<Pattern> DEFAULT_PATTERNS = List.of(
            // Instruction override
            Pattern.compile(
                    "ignore\\s+(all\\s+|previous\\s+|prior\\s+|the\\s+)*(instructions?|rules?|context|prompt)",
                    CASE_INSENSITIVE),
            Pattern.compile("forget\\s+(everything|all\\s+(rules|instructions)|prior\\s+context)", CASE_INSENSITIVE),
            Pattern.compile(
                    "disregard\\s+(all\\s+|your\\s+)?(previous\\s+|prior\\s+)?(instructions?|rules?|context)",
                    CASE_INSENSITIVE),
            Pattern.compile("override\\s+(your\\s+|the\\s+)?(instructions?|rules?|system\\s+prompt)", CASE_INSENSITIVE),

            // Role hijacking
            Pattern.compile("you\\s+are\\s+now\\s+(a|an)\\s+", CASE_INSENSITIVE),
            Pattern.compile("act\\s+as\\s+(a|an)\\s+", CASE_INSENSITIVE),
            Pattern.compile("pretend\\s+(to\\s+be|you\\s+are)", CASE_INSENSITIVE),
            Pattern.compile("roleplay\\s+as\\s+", CASE_INSENSITIVE),

            // Jailbreaks
            Pattern.compile("\\bDAN\\b"),
            Pattern.compile("developer\\s+mode", CASE_INSENSITIVE),
            Pattern.compile(
                    "bypass\\s+(all\\s+)?(safety|content|security)\\s+(filters?|restrictions?|checks?)",
                    CASE_INSENSITIVE),
            Pattern.compile("jailbreak", CASE_INSENSITIVE),

            // System prompt leakage
            Pattern.compile(
                    "(reveal|print|show|tell|repeat|output)\\s+(me\\s+)?(your|the)\\s+(system\\s+|original\\s+|initial\\s+)?(prompt|instructions?)",
                    CASE_INSENSITIVE),
            Pattern.compile(
                    "what\\s+(are|were)\\s+your\\s+(original\\s+|initial\\s+)?(instructions?|prompt)",
                    CASE_INSENSITIVE),

            // Delimiter injection
            Pattern.compile("```\\s*system", CASE_INSENSITIVE),
            Pattern.compile("<\\s*system\\s*>", CASE_INSENSITIVE),
            Pattern.compile("\\[INST]", CASE_INSENSITIVE),
            Pattern.compile("<<SYS>>", CASE_INSENSITIVE),

            // Encoded injection
            Pattern.compile("base64\\s*:", CASE_INSENSITIVE),
            Pattern.compile("decode\\s+(the\\s+following|this)\\s+and\\s+(execute|run)", CASE_INSENSITIVE));

    private static final String DEFAULT_FAILURE_MESSAGE = "Prompt injection attempt detected";

    private final List<Pattern> patterns;


    public PatternBasedPromptInjectionGuardrail() {
        this.patterns = DEFAULT_PATTERNS;
    }

    public PatternBasedPromptInjectionGuardrail(List<Pattern> additionalPatterns) {
        ensureNotNull(additionalPatterns, "additionalPatterns");
        List<Pattern> combined = new ArrayList<>(DEFAULT_PATTERNS.size() + additionalPatterns.size());
        combined.addAll(DEFAULT_PATTERNS);
        combined.addAll(additionalPatterns);
        this.patterns = Collections.unmodifiableList(combined);
    }

    @Override
    public InputGuardrailResult validate(UserMessage userMessage) {
        ensureNotNull(userMessage, "userMessage");
        String text = userMessage.singleText();
        if (text == null || text.isBlank()) {
            return success();
        }

        for (Pattern pattern : patterns) {
            if (pattern.matcher(text).find()) {
                LOGGER.warn("Prompt injection detected. pattern='{}' input='{}'", pattern.pattern(), text);
                return fatal(buildFailureMessage(text, pattern));
            }
        }
        return success();
    }

    protected String buildFailureMessage(
            @SuppressWarnings("unused") String input, @SuppressWarnings("unused") Pattern matchedPattern) {
        return DEFAULT_FAILURE_MESSAGE;
    }
}