package com.supporthub.client;

import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.service.annotation.GetExchange;
import org.springframework.web.service.annotation.HttpExchange;

/**
 * A declarative HTTP client for the company's customer directory service.
 * Spring generates the implementation at startup; see {@link ClientConfig}.
 */
@HttpExchange(url = "/customers", accept = "application/json")
public interface CustomerDirectoryClient {

    @GetExchange("/{email}")
    CustomerProfile findByEmail(@PathVariable String email);
}
