package com.example.concurrent;


import com.example.concurrent.infra.TicketGateway;
import com.example.concurrent.infra.TicketMapper;
import com.example.concurrent.model.TicketSummary;
import com.example.concurrent.service.TicketService;
import org.junit.jupiter.api.Test;


import java.time.Duration;
import java.util.List;
import java.util.stream.IntStream;


import static org.junit.jupiter.api.Assertions.*;


public class TicketServiceTest {


@Test
void compareStrategies() {
int n = 100;
int cap = 20;
Duration latency = Duration.ofMillis(200);


var gateway = new TicketGateway(latency);
var mapper = new TicketMapper();
var service = new TicketService(gateway, mapper);
List<Integer> ids = IntStream.range(0, n).boxed().toList();


long t1 = time(() -> service.buildWithSemaphore(ids, cap));
long t2 = time(() -> service.buildWithFixedPool(ids, cap));
long t3 = time(() -> service.buildWithStructuredScope(ids, cap));


// All should return n items
assertEquals(n, service.buildWithSemaphore(ids, cap).size());
assertEquals(n, service.buildWithFixedPool(ids, cap).size());
assertEquals(n, service.buildWithStructuredScope(ids, cap).size());


// Expected ideal time ~= ceil(n/cap) * latency
long expectedBatchMillis = (long) Math.ceil(n / (double) cap) * latency.toMillis();


System.out.printf("Semaphore: %d ms%n", t1);
System.out.printf("Fixed pool: %d ms%n", t2);
System.out.printf("Structured: %d ms%n", t3);
System.out.printf("Expected ideal: %d ms%n", expectedBatchMillis);


// Sanity checks: each strategy should complete within +1s of the ideal estimate
long slack = 1000; // allow headroom for CI/JVM noise
assertTrue(t1 <= expectedBatchMillis + slack, "semaphore too slow");
assertTrue(t2 <= expectedBatchMillis + slack, "fixed-pool too slow");
assertTrue(t3 <= expectedBatchMillis + slack, "structured too slow");
}


private static long time(Runnable r) {
long t0 = System.nanoTime();
r.run();
return (System.nanoTime() - t0) / 1_000_000;
}
}