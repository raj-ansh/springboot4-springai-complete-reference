package com.supporthub.kb;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jdbc.repository.config.EnableJdbcAuditing;

/** Enables @CreatedDate and friends for Spring Data JDBC entities. */
@Configuration
@EnableJdbcAuditing
public class JdbcConfig {
}
