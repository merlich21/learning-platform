package com.example.learningplatform.exception;

public class PlatformException extends RuntimeException {
    public enum Kind {NOT_FOUND, INVALID, CONFLICT, FORBIDDEN}

    private final Kind kind;

    public PlatformException(Kind kind, String message) {
        super(message);
        this.kind = kind;
    }

    public Kind getKind() {
        return kind;
    }

    public static PlatformException missing(String message) {
        return new PlatformException(Kind.NOT_FOUND, message);
    }

    public static PlatformException invalid(String message) {
        return new PlatformException(Kind.INVALID, message);
    }

    public static PlatformException conflict(String message) {
        return new PlatformException(Kind.CONFLICT, message);
    }

    public static PlatformException forbidden(String message) {
        return new PlatformException(Kind.FORBIDDEN, message);
    }
}
