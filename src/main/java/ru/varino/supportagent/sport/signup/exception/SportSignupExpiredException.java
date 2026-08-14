package ru.varino.supportagent.sport.signup.exception;

public class SportSignupExpiredException extends RuntimeException {

    public SportSignupExpiredException() {
        super("Срок подтверждения записи истёк");
    }
}
