package ru.sbrf.monitoringtest.service.explorer;

public class RepositoryNotFoundException extends RuntimeException {
    public RepositoryNotFoundException(String message, String code) {
        super(message.formatted(code));
    }
}
