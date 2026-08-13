package ru.varino.supportagent.telegram.sender;

public class TelegramDeliveryException extends RuntimeException {
    public TelegramDeliveryException(String message, Throwable cause) {
        super(message, cause);
    }
}
