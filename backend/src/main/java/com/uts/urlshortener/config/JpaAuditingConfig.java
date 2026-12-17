package com.uts.urlshortener.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

/**
 * Enables JPA auditing outside the main application class so web slice tests
 * do not require JPA metamodel beans.
 */
@Configuration
@EnableJpaAuditing
public class JpaAuditingConfig {
}
