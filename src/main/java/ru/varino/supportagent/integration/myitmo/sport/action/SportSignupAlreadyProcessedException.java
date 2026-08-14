package ru.varino.supportagent.integration.myitmo.sport.action;

public class SportSignupAlreadyProcessedException extends RuntimeException {

    public SportSignupAlreadyProcessedException() {
        super("Заявка уже обработана");
    }
}
