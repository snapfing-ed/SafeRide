package com.saferide.backend.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;

/**
 * Enables Spring's @Async support.
 *
 * Without this, @Async on methods like EmailService.send() is a silent
 * no-op — Spring runs the method synchronously on the calling thread with
 * no error or warning. This was discovered when a ride-request's HTTP
 * response (and its WebSocket broadcast to nearby riders) was blocked for
 * ~28 seconds behind a slow/failing Gmail SMTP call, because EmailService
 * was never actually running asynchronously despite the @Async annotation.
 */
@Configuration
@EnableAsync
public class AsyncConfig {
}
