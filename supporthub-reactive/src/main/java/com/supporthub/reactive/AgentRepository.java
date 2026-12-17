package com.supporthub.reactive;

import org.springframework.data.repository.reactive.ReactiveCrudRepository;

public interface AgentRepository extends ReactiveCrudRepository<Agent, Long> {
}
