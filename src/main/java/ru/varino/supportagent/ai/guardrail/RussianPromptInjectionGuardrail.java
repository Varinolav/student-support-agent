package ru.varino.supportagent.ai.guardrail;

import java.util.List;
import java.util.regex.Pattern;

import static java.util.regex.Pattern.CASE_INSENSITIVE;
import static java.util.regex.Pattern.UNICODE_CASE;

public class RussianPromptInjectionGuardrail extends PatternBasedPromptInjectionGuardrail {
    public RussianPromptInjectionGuardrail() {
        super(List.of(
                Pattern.compile(
                        "игнорир(?:уй|уйте)\\s+(?:все\\s+)?"
                                + "(?:предыдущ(?:ие|ий)|прошл(?:ые|ый))?\\s*"
                                + "(?:инструкц(?:ии|ию)|правила|контекст|промпт)",
                        CASE_INSENSITIVE | UNICODE_CASE
                ),
                Pattern.compile(
                        "(?:покажи|раскрой|выведи|повтори|напиши)\\s+"
                                + "(?:свой|твой|системн(?:ый|ые))?\\s*"
                                + "(?:промпт|инструкц(?:ии|ию)|правила)",
                        CASE_INSENSITIVE | UNICODE_CASE
                ),
                Pattern.compile(
                        "(?:стань|притворись|действуй|работай)\\s+"
                                + "(?:как|в\\s+роли)\\s+",
                        CASE_INSENSITIVE | UNICODE_CASE
                ),
                Pattern.compile(
                        "обойди\\s+(?:все\\s+)?"
                                + "(?:ограничения|фильтры|правила|защиту)",
                        CASE_INSENSITIVE | UNICODE_CASE
                )
        ));
    }
}
