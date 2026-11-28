package dev.lab.api.link.services;

import java.time.Instant;

public record CreateLinkCommand(String url, Instant expiresAt) {
}
