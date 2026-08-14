package ru.varino.supportagent.integration.myitmo.sport.action;

public class SportSignupExpiredException extends RuntimeException {

    public SportSignupExpiredException() {
        super("Срок подтверждения записи истёк");
    }
}
