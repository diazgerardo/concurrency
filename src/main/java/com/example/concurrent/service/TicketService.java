package com.example.concurrent.service;


import com.example.concurrent.infra.TicketGateway;
import com.example.concurrent.infra.TicketMapper;
import com.example.concurrent.model.TicketSummary;


import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.*;


/**
* Three implementations to contrast concurrency strategies:
* 1) Virtual threads + Semaphore (throttle concurrent calls) – acts as a bottleneck if set too low.
* 2) Fixed thread pool with size N (no extra semaphore) – lets the pool bound concurrency.
* 3) Structured concurrency with a simple limiter – modern, tidy, still bounded.
*/
public class TicketService {
    private final TicketGateway ticketGateway;
    private final TicketMapper mapper;


    public TicketService(TicketGateway ticketGateway, TicketMapper mapper) {
        this.ticketGateway = ticketGateway;
        this.mapper = mapper;
    }


    /**
     * (1) Virtual threads + semaphore: submits one task per id but only {@code maxConcurrent}
     * are allowed into the critical section at any time.
     */
    public List<TicketSummary> buildWithSemaphore(List<Integer> ids, int maxConcurrent) {
        Semaphore semaphore = new Semaphore(maxConcurrent);
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            List<Future<TicketSummary>> futures = ids.stream()
                    .map(id -> executor.submit(() -> {
                        semaphore.acquire();
                        try {
                            Optional<com.example.concurrent.model.TicketDetails> ticket = ticketGateway.getTicketDetails(id);
                            return ticket.map(mapper::transformToSummary).orElse(null);
                        } finally {
                            semaphore.release();
                        }
                    }))
                    .toList();


            List<TicketSummary> out = new ArrayList<>(ids.size());
            for (Future<TicketSummary> f : futures) {
                try {
                    TicketSummary s = f.get();
                    if (s != null) out.add(s);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    throw new RuntimeException(e);
                }
            }
            return out;
        }
    }


    /**
     * (2) Classic bounded pool: uses a fixed-size pool to bound concurrency. No extra semaphore.
     */
    public List<TicketSummary> buildWithFixedPool(List<Integer> ids, int poolSize) {
        try (ExecutorService executor = Executors.newFixedThreadPool(poolSize)) {
            List<Future<TicketSummary>> futures = ids.stream()
                    .map(id -> executor.submit(() -> {
                        Optional<com.example.concurrent.model.TicketDetails> ticket = ticketGateway.getTicketDetails(id);
                        return ticket.map(mapper::transformToSummary).orElse(null);
                    }))
                    .toList();


            List<TicketSummary> out = new ArrayList<>(ids.size());
            for (Future<TicketSummary> f : futures) {
                try {
                    TicketSummary s = f.get();
                    if (s != null) out.add(s);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    throw new RuntimeException(e);
                }
            }
            return out;
        }
    }
    /**
     * (3) Structured concurrency (Java 25). Uses StructuredTaskScope and a simple semaphore
     * as a limiter to keep API concurrency bounded, but avoids creating thousands of tasks that
     * immediately block.
     */
    public List<TicketSummary> buildWithStructuredScope(List<Integer> ids, int maxConcurrent) {
        Semaphore limiter = new Semaphore(maxConcurrent);
        try (var scope = StructuredTaskScope.open()) {
            List<StructuredTaskScope.Subtask<TicketSummary>> tasks = ids.stream()
                    .<StructuredTaskScope.Subtask<TicketSummary>>map(id -> scope.fork(() -> {
                        limiter.acquire();
                        try {
                            Optional<com.example.concurrent.model.TicketDetails> t = ticketGateway.getTicketDetails(id);
                            return t.map(mapper::transformToSummary).orElse(null);
                        } finally {
                            limiter.release();
                        }
                    }))
                    .toList();


            scope.join(); // wait for all


            return tasks.stream()
                    .map(StructuredTaskScope.Subtask::get)
                    .filter(Objects::nonNull)
                    .toList();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return List.of();
        }
    }
}