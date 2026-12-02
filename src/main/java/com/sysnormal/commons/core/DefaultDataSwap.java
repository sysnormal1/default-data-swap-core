package com.sysnormal.commons.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.Marker;
import org.slf4j.event.Level;
import org.slf4j.spi.LoggingEventBuilder;

import java.util.Objects;


/**
 * Default class for represent generic data swap between processes.
 *
 * <h2>Logging of exceptions</h2>
 * {@link #setException(Exception)} and {@link #setException(Exception, Marker)} log the exception they receive, so a
 * {@code catch} that only stores the exception in the swap still leaves a trace in the application log:
 * <ul>
 *   <li><b>Logger:</b> the class that called {@code setException} (not {@code DefaultDataSwap}), so the log shows where
 *       the exception was handled and follows that class's log configuration.</li>
 *   <li><b>Level:</b> decided by {@link #httpStatusCode} after it is normalized: {@code 4xx} is a problem of the caller
 *       (malformed request, access denied...) and is logged as {@code WARN}; anything else ({@code 5xx}, or a code
 *       outside {@code 4xx}) is a failure of the process and is logged as {@code ERROR}. To log a caller error, set
 *       {@code httpStatusCode} <i>before</i> calling {@code setException}.</li>
 *   <li><b>Marker:</b> optional. When given, it is passed to the logger untouched; this class never creates, inspects
 *       or interprets markers. What a marker means is up to whoever configures the logging (an appender, a filter, a
 *       monitoring tool...).</li>
 *   <li><b>Message:</b> {@code "<message> (HTTP <code>)"}, with the stack trace of the exception.</li>
 * </ul>
 * A {@code null} exception is not logged.
 *
 * @author aalencarvz1
 * @version 1.0.0
 */
public class DefaultDataSwap {

    private static final Logger logger = LoggerFactory.getLogger(DefaultDataSwap.class);
    private static final StackWalker STACK_WALKER = StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE);

    /**
     * the success indicative
     */
    public boolean success = false;

    /**
     * the data to swap
     */
    public Object data = null;

    /**
     * the message, if necessary
     */
    public String message = null;

    /**
     * the http status code
     */
    public Integer httpStatusCode = null;

    /**
     * the exception if occurs
     */
    public Exception exception = null;

    public DefaultDataSwap() {}

    public DefaultDataSwap(boolean success, String message) {
        this.success = success;
        this.message = message;
    }

    public DefaultDataSwap(DefaultDataSwap oldDataSwap, boolean ignoreException) {
        this.success = oldDataSwap.success;
        this.data = oldDataSwap.data;
        this.message = oldDataSwap.message;
        this.httpStatusCode = oldDataSwap.httpStatusCode;
        if (!ignoreException) {
            this.exception = oldDataSwap.exception;
        }
    }

    /**
     * Marks the swap as failed with the given exception and logs it (see the class documentation), without a marker.
     *
     * @param exception the exception; {@code null} only marks the failure
     */
    public void setException(Exception exception) {
        applyException(exception, null);
    }

    /**
     * Marks the swap as failed with the given exception and logs it (see the class documentation) with the given
     * marker.
     *
     * @param exception the exception; {@code null} only marks the failure
     * @param marker    passed to the logger as is; {@code null} logs without a marker
     */
    public void setException(Exception exception, Marker marker) {
        applyException(exception, marker);
    }

    private void applyException(Exception exception, Marker marker) {
        logger.debug("INIT {}.{}",this.getClass().getSimpleName(), "setException");
        this.success = false;
        this.httpStatusCode = Objects.requireNonNullElse(this.httpStatusCode, 500);
        this.exception = exception;
        if (200 == this.httpStatusCode) {
            this.httpStatusCode = 500;
        }
        if (Objects.nonNull(this.exception)) {
            if (!(this.message != null && !this.message.isEmpty()) && this.exception != null) {
                this.message = this.exception.getMessage();
            }
            log(this.exception, marker);
        }
        logger.debug("END {}.{}",this.getClass().getSimpleName(), "setException");
    }

    /** Level used for the current {@link #httpStatusCode}: {@code WARN} for {@code 4xx}, {@code ERROR} otherwise. */
    public Level exceptionLogLevel() {
        int status = Objects.requireNonNullElse(this.httpStatusCode, 500);
        return status >= 400 && status < 500 ? Level.WARN : Level.ERROR;
    }

    private void log(Exception exception, Marker marker) {
        try {
            LoggingEventBuilder event = LoggerFactory.getLogger(callerClass()).makeLoggingEventBuilder(exceptionLogLevel());
            if (marker != null) event = event.addMarker(marker);
            event.setCause(exception).log("{} (HTTP {})", this.message, this.httpStatusCode);
        } catch (RuntimeException e) {
            // logging must never break the flow that is handling the exception
            exception.printStackTrace();
        }
    }

    /** The first class in the stack that is not a {@code DefaultDataSwap} (or a subclass): who handled the exception. */
    private static Class<?> callerClass() {
        return STACK_WALKER.walk(frames -> frames
                .map(StackWalker.StackFrame::getDeclaringClass)
                .filter(c -> !DefaultDataSwap.class.isAssignableFrom(c))
                .findFirst()
                .orElse(DefaultDataSwap.class));
    }

    public void throwError() throws Exception {
        if (this.exception != null) {
            throw this.exception;
        } else {
            throw new Exception(this.message);
        }
    }
}
