package dev.rcakit.sample_app.domain;

public class OutOfStockException extends RuntimeException {
    public OutOfStockException(String product, int available, int requested) {
        super("Not enough stock for " + product + ": requested " + requested + ", available " + available);
    }
}