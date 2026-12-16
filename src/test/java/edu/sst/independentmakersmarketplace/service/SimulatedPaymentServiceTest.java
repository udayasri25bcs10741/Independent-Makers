package edu.sst.independentmakersmarketplace.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import edu.sst.independentmakersmarketplace.exception.PaymentDeclinedException;
import org.junit.jupiter.api.Test;

class SimulatedPaymentServiceTest {
    private final SimulatedPaymentService payments = new SimulatedPaymentService();

    @Test
    void approvalReturnsOnlyASimulatedReference() {
        assertTrue(payments.authorize("test-token").startsWith("sim_"));
    }

    @Test
    void declineTokenIsRejected() {
        assertThrows(PaymentDeclinedException.class, () -> payments.authorize("decline"));
    }
}
