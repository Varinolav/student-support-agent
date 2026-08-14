package ru.varino.supportagent.sport.signup.exception;

public class SportSignupNotFoundException extends RuntimeException {

    public SportSignupNotFoundException() {
        super("Заявка на запись не найдена");
    }
}
