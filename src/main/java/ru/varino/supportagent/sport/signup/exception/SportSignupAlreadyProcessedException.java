package ru.varino.supportagent.sport.signup.exception;

public class SportSignupAlreadyProcessedException extends RuntimeException {

    public SportSignupAlreadyProcessedException() {
        super("Заявка уже обработана");
    }
}
