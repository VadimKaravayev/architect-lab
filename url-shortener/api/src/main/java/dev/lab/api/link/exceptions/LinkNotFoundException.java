package dev.lab.api.link.exceptions;

public class LinkNotFoundException extends RuntimeException {
    public LinkNotFoundException(String linkNotFound) {
        super(linkNotFound);
    }
}
