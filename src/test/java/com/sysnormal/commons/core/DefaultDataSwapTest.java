package com.sysnormal.commons.core;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.slf4j.LoggerFactory;
import org.slf4j.Marker;
import org.slf4j.MarkerFactory;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DefaultDataSwapTest {

    private final ListAppender<ILoggingEvent> appender = new ListAppender<>();
    private final Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);

    @BeforeEach
    void attach() {
        appender.start();
        root.addAppender(appender);
    }

    @AfterEach
    void detach() {
        root.detachAppender(appender);
    }

    private List<ILoggingEvent> exceptionEvents() {
        return appender.list.stream().filter(e -> e.getThrowableProxy() != null).toList();
    }

    @Test
    void failureIsLoggedAsErrorUnderTheCallerClass() {
        DefaultDataSwap result = new DefaultDataSwap();
        IllegalStateException failure = new IllegalStateException("database is down");

        result.setException(failure);

        assertFalse(result.success);
        assertEquals(500, result.httpStatusCode);
        assertEquals("database is down", result.message);
        ILoggingEvent event = exceptionEvents().getFirst();
        assertEquals(Level.ERROR, event.getLevel());
        assertEquals(DefaultDataSwapTest.class.getName(), event.getLoggerName());
        assertEquals("database is down (HTTP 500)", event.getFormattedMessage());
        assertEquals(IllegalStateException.class.getName(), event.getThrowableProxy().getClassName());
        assertNull(event.getMarkerList());
    }

    @Test
    void callerErrorIsLoggedAsWarn() {
        DefaultDataSwap result = new DefaultDataSwap();
        result.httpStatusCode = 400;

        result.setException(new IllegalArgumentException("missing field"));

        assertEquals(400, result.httpStatusCode);
        assertEquals(Level.WARN, exceptionEvents().getFirst().getLevel());
    }

    @Test
    void successCodeBecomesFailure() {
        DefaultDataSwap result = new DefaultDataSwap();
        result.httpStatusCode = 200;

        result.setException(new RuntimeException("boom"));

        assertEquals(500, result.httpStatusCode);
        assertEquals(Level.ERROR, exceptionEvents().getFirst().getLevel());
    }

    @Test
    void markerIsPassedAsIs() {
        Marker marker = MarkerFactory.getMarker("ANY_MARKER");
        DefaultDataSwap result = new DefaultDataSwap();

        result.setException(new RuntimeException("boom"), marker);

        List<Marker> markers = exceptionEvents().getFirst().getMarkerList();
        assertEquals(1, markers.size());
        assertSame(marker, markers.getFirst());
    }

    @Test
    void subclassIsSkippedWhenFindingTheCaller() {
        class Swap extends DefaultDataSwap {
        }
        new Swap().setException(new RuntimeException("boom"));

        assertEquals(DefaultDataSwapTest.class.getName(), exceptionEvents().getFirst().getLoggerName());
    }

    @Test
    void nullExceptionOnlyMarksTheFailure() {
        DefaultDataSwap result = new DefaultDataSwap();
        result.success = true;

        result.setException(null);

        assertFalse(result.success);
        assertTrue(exceptionEvents().isEmpty());
    }
}
