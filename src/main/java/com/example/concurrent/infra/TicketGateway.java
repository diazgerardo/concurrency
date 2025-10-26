package com.example.concurrent.infra;


import com.example.concurrent.model.TicketDetails;


import java.time.Duration;
import java.util.Optional;


/**
* Dummy gateway simulating a remote service. It sleeps for a fixed latency
* and returns a simple payload. In real life, this would perform an HTTP call.
*/
public class TicketGateway {
private final Duration latency;


public TicketGateway(Duration latency) {
this.latency = latency;
}


public Optional<TicketDetails> getTicketDetails(int id) {
try {
Thread.sleep(latency.toMillis());
} catch (InterruptedException e) {
Thread.currentThread().interrupt();
return Optional.empty();
}
return Optional.of(new TicketDetails(id, "payload-" + id));
}
}