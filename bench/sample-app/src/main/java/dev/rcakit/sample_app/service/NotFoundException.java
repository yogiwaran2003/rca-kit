package dev.rcakit.sample_app.service;

public class NotFoundException extends RuntimeException {
    public NotFoundException(String message) { super(message); }
}