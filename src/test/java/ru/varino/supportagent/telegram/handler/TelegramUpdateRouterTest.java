package ru.varino.supportagent.telegram.handler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.telegram.telegrambots.meta.api.objects.Update;

import java.util.List;

import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TelegramUpdateRouterTest {
    @Mock
    private TelegramUpdateHandler firstHandler;

    @Mock
    private TelegramUpdateHandler secondHandler;

    @Mock
    private TelegramErrorHandler telegramErrorHandler;

    @Mock
    private Update update;

    private TelegramUpdateRouter router;

    @BeforeEach
    void setUp() {
        router = new TelegramUpdateRouter(List.of(firstHandler, secondHandler), telegramErrorHandler);
    }

    @Test
    void handlesUpdateWithFirstSupportingHandler() {
        when(firstHandler.supports(update)).thenReturn(true);

        router.route(update);

        verify(firstHandler).handle(update);
        verify(secondHandler, never()).supports(update);
        verify(telegramErrorHandler, never()).handle(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void skipsUnsupportedHandlerAndUsesNextSupportingHandler() {
        when(firstHandler.supports(update)).thenReturn(false);
        when(secondHandler.supports(update)).thenReturn(true);

        router.route(update);

        InOrder inOrder = inOrder(firstHandler, secondHandler);
        inOrder.verify(firstHandler).supports(update);
        inOrder.verify(secondHandler).supports(update);
        inOrder.verify(secondHandler).handle(update);
        verify(telegramErrorHandler, never()).handle(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void doesNothingWhenNoHandlerSupportsUpdate() {
        when(firstHandler.supports(update)).thenReturn(false);
        when(secondHandler.supports(update)).thenReturn(false);

        router.route(update);

        verify(firstHandler, never()).handle(update);
        verify(secondHandler, never()).handle(update);
        verify(telegramErrorHandler, never()).handle(org.mockito.ArgumentMatchers.any(), org.mockito.ArgumentMatchers.any());
    }

    @Test
    void delegatesHandlerExceptionToCentralErrorHandler() {
        RuntimeException exception = new RuntimeException("MyITMO unavailable");
        when(firstHandler.supports(update)).thenReturn(true);
        doThrow(exception).when(firstHandler).handle(update);

        router.route(update);

        verify(telegramErrorHandler).handle(update, exception);
    }
}
