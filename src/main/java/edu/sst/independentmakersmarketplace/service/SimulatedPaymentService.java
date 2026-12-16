package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.exception.PaymentDeclinedException;
import java.util.UUID;
import org.springframework.stereotype.Service;

/** A deterministic payment stub for learning and local development. It never contacts a payment network. */
@Service
public class SimulatedPaymentService {
    public String authorize(String paymentToken) {
        if (paymentToken.equalsIgnoreCase("decline") || paymentToken.toLowerCase(java.util.Locale.ROOT).startsWith("declined-")) {
            throw new PaymentDeclinedException("The simulated payment was declined");
        }
        return "sim_" + UUID.randomUUID();
    }
}
