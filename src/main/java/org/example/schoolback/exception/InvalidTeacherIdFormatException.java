package org.example.schoolback.exception;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.exc.MismatchedInputException;

public final class InvalidTeacherIdFormatException extends MismatchedInputException {
    public InvalidTeacherIdFormatException(JsonParser parser) {
        super(parser, "Идентификатор преподавателя должен быть целым числом", Long.class);
    }
}
