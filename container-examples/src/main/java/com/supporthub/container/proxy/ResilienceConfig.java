package com.supporthub.container.proxy;

import org.springframework.context.annotation.Configuration;
import org.springframework.resilience.annotation.EnableResilientMethods;

/** Turns on proxies for Spring Framework 7's @Retryable and @ConcurrencyLimit. */
@Configuration(proxyBeanMethods = false)
@EnableResilientMethods
class ResilienceConfig {
}
