package com.supporthub.reactive;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table
public record Agent(@Id Long id, String name) {
}
