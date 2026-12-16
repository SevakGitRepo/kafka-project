package com.example.consumer.alerts;

import com.example.consumer.model.LogEvent;
import com.example.consumer.model.LogLevel;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AlertServiceTest {

    private static final Instant T0 = Instant.parse("2026-01-01T00:00:00Z");

    private final AlertService service = new AlertService(3, Duration.ofSeconds(60));

    private static LogEvent event(String svc, LogLevel level, Instant at) {
        return new LogEvent("id", svc, level, "msg", at);
    }

    @Test
    void fatalRaisesAlertImmediately() {
        service.evaluate(event("auth", LogLevel.FATAL, T0));

        assertThat(service.all()).singleElement()
                .satisfies(a -> assertThat(a.reason()).isEqualTo("FATAL log received"));
    }

    @Test
    void errorBurstInsideWindowRaisesOneAlert() {
        for (int i = 0; i < 3; i++) service.evaluate(event("order", LogLevel.ERROR, T0.plusSeconds(i * 10)));

        assertThat(service.all()).singleElement()
                .satisfies(a -> assertThat(a.reason()).startsWith("3 ERRORs"));
    }

    @Test
    void errorsSpreadBeyondWindowDoNotAlert() {
        // e.g. a replayed backlog: read in milliseconds, but originally minutes apart
        service.evaluate(event("order", LogLevel.ERROR, T0));
        service.evaluate(event("order", LogLevel.ERROR, T0.plusSeconds(61)));
        service.evaluate(event("order", LogLevel.ERROR, T0.plusSeconds(122)));

        assertThat(service.all()).isEmpty();
    }

    @Test
    void errorsAreCountedPerService() {
        service.evaluate(event("a", LogLevel.ERROR, T0));
        service.evaluate(event("b", LogLevel.ERROR, T0));
        service.evaluate(event("a", LogLevel.ERROR, T0));
        service.evaluate(event("b", LogLevel.ERROR, T0));

        assertThat(service.all()).isEmpty();
    }

    @Test
    void lowerLevelsNeverAlert() {
        for (LogLevel l : new LogLevel[]{LogLevel.DEBUG, LogLevel.INFO, LogLevel.WARN}) {
            for (int i = 0; i < 5; i++) service.evaluate(event("x", l, T0));
        }
        assertThat(service.all()).isEmpty();
    }

    @Test
    void keepsOnlyNewest200Alerts() {
        for (int i = 0; i < 250; i++) service.evaluate(event("svc-" + i, LogLevel.FATAL, T0));

        assertThat(service.all()).hasSize(200);
        assertThat(service.all().get(0).service()).isEqualTo("svc-249");
    }

    @Test
    void rejectsInvalidConfig() {
        assertThatThrownBy(() -> new AlertService(0, Duration.ofSeconds(1))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new AlertService(1, Duration.ZERO)).isInstanceOf(IllegalArgumentException.class);
    }
}
