package ru.varino.supportagent.integration.myitmo.sport.action;

public class SportSignupNotFoundException extends RuntimeException {

    public SportSignupNotFoundException() {
        super("Заявка на запись не найдена");
    }
}
