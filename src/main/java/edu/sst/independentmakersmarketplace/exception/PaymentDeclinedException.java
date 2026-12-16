package edu.sst.independentmakersmarketplace.exception;

public class PaymentDeclinedException extends RuntimeException {
    public PaymentDeclinedException(String message) { super(message); }
}
