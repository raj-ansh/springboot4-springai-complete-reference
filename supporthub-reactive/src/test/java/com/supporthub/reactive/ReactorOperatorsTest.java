package com.supporthub.reactive;

import static org.assertj.core.api.Assertions.assertThat;
import java.util.concurrent.CopyOnWriteArrayList;
import reactor.util.retry.Retry;
import reactor.core.publisher.Sinks;
import reactor.core.scheduler.Schedulers;
import org.junit.jupiter.api.Test;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.test.StepVerifier;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Chapter 15's tour of Reactor, written as executable tests with {@link StepVerifier}.
 */
class ReactorOperatorsTest {

    @Test
    void nothingHappensUntilYouSubscribe() {
        AtomicInteger calls = new AtomicInteger();
        Mono<Integer> lazy = Mono.fromCallable(calls::incrementAndGet);

        assertCalls(calls, 0);          // assembled, not executed
        StepVerifier.create(lazy).expectNext(1).verifyComplete();
        assertCalls(calls, 1);
    }

    private static void assertCalls(AtomicInteger calls, int expected) {
        org.assertj.core.api.Assertions.assertThat(calls).hasValue(expected);
    }

    @Test
    void mapFilterAndCollect() {
        Flux<String> subjects = Flux.just("VPN drops", "Invoice missing", "VPN slow")
                .filter(s -> s.startsWith("VPN"))
                .map(String::toUpperCase);

        StepVerifier.create(subjects.collectList())
                .expectNext(List.of("VPN DROPS", "VPN SLOW"))
                .verifyComplete();
    }

    @Test
    void flatMapInterleavesButConcatMapKeepsOrder() {
        // each value is delayed by itself in seconds, on a virtual clock
        StepVerifier.withVirtualTime(() -> Flux.just(3, 1, 2)
                        .concatMap(n -> Mono.just(n).delayElement(Duration.ofSeconds(n))))
                .thenAwait(Duration.ofSeconds(6))   // 3 + 1 + 2, one after another
                .expectNext(3, 1, 2)
                .verifyComplete();

        StepVerifier.withVirtualTime(() -> Flux.just(3, 1, 2)
                        .flatMap(n -> Mono.just(n).delayElement(Duration.ofSeconds(n))))
                .thenAwait(Duration.ofSeconds(3))   // all three wait at the same time
                .expectNext(1, 2, 3)
                .verifyComplete();
    }

    @Test
    void zipCombinesPairwise() {
        Flux<String> agents = Flux.just("Arjun", "Bea");
        Flux<Long> tickets = Flux.just(101L, 102L, 103L);

        StepVerifier.create(Flux.zip(agents, tickets, (a, t) -> a + "#" + t))
                .expectNext("Arjun#101", "Bea#102")   // stops when the shorter source ends
                .verifyComplete();
    }

    @Test
    void virtualTimeTestsSlowStreamsInstantly() {
        StepVerifier.withVirtualTime(() -> Flux.interval(Duration.ofMinutes(1)).take(3))
                .expectSubscription()
                .thenAwait(Duration.ofMinutes(3))
                .expectNext(0L, 1L, 2L)
                .verifyComplete();
    }

    @Test
    void errorsAreValuesYouCanRecoverFrom() {
        AtomicInteger attempts = new AtomicInteger();
        Mono<String> flaky = Mono.fromCallable(() -> {
            if (attempts.incrementAndGet() < 3) {
                throw new IllegalStateException("directory unavailable");
            }
            return "ENTERPRISE";
        });

        StepVerifier.create(flaky.retry(2)).expectNext("ENTERPRISE").verifyComplete();

        Mono<String> alwaysFails = Mono.error(new IllegalStateException("down"));
        StepVerifier.create(alwaysFails.onErrorResume(e -> Mono.just("STANDARD")))
                .expectNext("STANDARD").verifyComplete();
    }

    @Test
    void bufferGroupsElements() {
        StepVerifier.create(Flux.range(1, 5).buffer(2))
                .expectNext(List.of(1, 2), List.of(3, 4), List.of(5))
                .verifyComplete();
    }

    @Test
    void backpressureLetsTheSubscriberSetThePace() {
        StepVerifier.create(Flux.range(1, 100), 2)   // request only 2 at first
                .expectNext(1, 2)
                .thenRequest(1)
                .expectNext(3)
                .thenCancel()
                .verify();
    }

    @Test
    void publishOnMovesEverythingDownstreamToAnotherThread() {
        List<String> threads = new CopyOnWriteArrayList<>();
        Flux<Integer> flux = Flux.range(1, 2)
                .doOnNext(n -> threads.add("before " + Thread.currentThread().getName()))
                .publishOn(Schedulers.parallel())
                .doOnNext(n -> threads.add("after " + Thread.currentThread().getName()));

        StepVerifier.create(flux).expectNext(1, 2).verifyComplete();
        assertThat(threads.getFirst()).isEqualTo("before main");
        assertThat(threads.getLast()).startsWith("after parallel-");
    }

    @Test
    void blockingCallsBelongOnBoundedElastic() {
        Mono<String> legacyCall = Mono.fromCallable(() -> {
                    Thread.sleep(50);             // stands in for JDBC or a blocking SDK
                    return Thread.currentThread().getName();
                })
                .subscribeOn(Schedulers.boundedElastic());

        StepVerifier.create(legacyCall)
                .assertNext(name -> assertThat(name).startsWith("boundedElastic-"))
                .verifyComplete();
    }

    @Test
    void blockingOnANonBlockingThreadIsRejected() {
        Mono<String> mistake = Mono.just("ticket")
                .publishOn(Schedulers.parallel())
                // A value that is not there yet: block() would have to wait for it.
                .map(t -> Mono.just("agent").delayElement(Duration.ofMillis(10)).block());

        StepVerifier.create(mistake)
                .expectErrorSatisfies(e -> {
                    assertThat(e).isInstanceOf(IllegalStateException.class)
                            .hasMessageContaining("not supported in thread parallel-");
                })
                .verify();
    }

    @Test
    void timeoutFallsBackInVirtualTime() {
        StepVerifier.withVirtualTime(() -> Mono.delay(Duration.ofSeconds(10))
                        .map(x -> "fresh tier")
                        .timeout(Duration.ofSeconds(2), Mono.just("cached tier")))
                .expectSubscription()
                .thenAwait(Duration.ofSeconds(2))
                .expectNext("cached tier")
                .verifyComplete();
    }

    @Test
    void retryWithExponentialBackoff() {
        AtomicInteger attempts = new AtomicInteger();
        Mono<String> flaky = Mono.defer(() -> attempts.incrementAndGet() < 3
                ? Mono.error(new IllegalStateException("directory busy"))
                : Mono.just("ENTERPRISE"));

        Retry threeTimes = Retry.backoff(3, Duration.ofSeconds(1));   // ~1 s, 2 s, 4 s + jitter
        StepVerifier.withVirtualTime(() -> flaky.retryWhen(threeTimes))
                .expectSubscription()
                .thenAwait(Duration.ofMinutes(1))
                .expectNext("ENTERPRISE")
                .verifyComplete();
        assertThat(attempts).hasValue(3);

        Mono<String> down = Mono.error(new IllegalStateException("directory down"));
        Retry twice = Retry.backoff(2, Duration.ofSeconds(1));
        StepVerifier.withVirtualTime(() -> down.retryWhen(twice))
                .expectSubscription()
                .thenAwait(Duration.ofMinutes(1))
                .expectErrorSatisfies(e -> {
                    assertThat(e).hasMessageStartingWith("Retries exhausted: 2/2")
                            .hasCauseInstanceOf(IllegalStateException.class);
                })
                .verify();
    }

    @Test
    void coldPublishersReplayButHotOnesOnlyShareWhatHappensNow() {
        Flux<Integer> cold = Flux.just(1, 2, 3);
        StepVerifier.create(cold).expectNext(1, 2, 3).verifyComplete();
        StepVerifier.create(cold).expectNext(1, 2, 3).verifyComplete();

        Sinks.Many<String> hot = Sinks.many().multicast().directBestEffort();
        assertThat(hot.tryEmitNext("before anyone listened"))
                .isEqualTo(Sinks.EmitResult.FAIL_ZERO_SUBSCRIBER);
        StepVerifier.create(hot.asFlux().take(1))
                .then(() -> hot.tryEmitNext("ticket 42 opened"))
                .expectNext("ticket 42 opened")
                .verifyComplete();
    }
}
