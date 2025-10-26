package com.example.concurrent;


import com.example.concurrent.infra.TicketGateway;
import com.example.concurrent.infra.TicketMapper;
import com.example.concurrent.model.TicketSummary;
import com.example.concurrent.service.TicketService;


import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.stream.IntStream;


public class App {
public static void main(String[] args) {
int n = 100; // number of tickets
int concurrency = 20; // cap
Duration latency = Duration.ofMillis(200); // per-call latency


var gateway = new TicketGateway(latency);
var mapper = new TicketMapper();
var service = new TicketService(gateway, mapper);
List<Integer> ids = IntStream.range(0, n).boxed().toList();


run("Semaphore + VirtualThreads", () -> service.buildWithSemaphore(ids, concurrency));
run("FixedThreadPool", () -> service.buildWithFixedPool(ids, concurrency));
run("StructuredScope + limiter", () -> service.buildWithStructuredScope(ids, concurrency));
}


private static void run(String label, SupplierWithException<List<TicketSummary>> task) {
Instant t0 = Instant.now();
List<TicketSummary> result = task.getUnchecked();
long ms = Duration.between(t0, Instant.now()).toMillis();
System.out.printf("%-28s -> %,4d items in %,6d ms%n", label, result.size(), ms);
}


@FunctionalInterface
interface SupplierWithException<T> {
T get() throws Exception;
default T getUnchecked() {
try { return get(); } catch (Exception e) { throw new RuntimeException(e); }
}
}
}