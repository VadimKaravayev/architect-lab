package dev.lab.api.link.exceptions;

public class LinkGoneException extends RuntimeException {
    public LinkGoneException(String message) {
        super(message);
    }
}
