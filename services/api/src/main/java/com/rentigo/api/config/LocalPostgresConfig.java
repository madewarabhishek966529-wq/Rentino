package com.rentigo.api.config;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import jakarta.annotation.PreDestroy;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import javax.sql.DataSource;
import java.io.IOException;

/**
 * Starts an embedded real PostgreSQL instance when running with the "local" Spring profile,
 * so the API runs with a single command and no Docker / external PostgreSQL install.
 */
@Configuration
@Profile("local")
public class LocalPostgresConfig {

    private EmbeddedPostgres postgres;

    @Bean
    public DataSource dataSource() throws IOException {
        postgres = EmbeddedPostgres.start();
        // stringtype=unspecified lets String values be stored in jsonb columns
        String url = postgres.getJdbcUrl("postgres", "postgres");
        url = url + (url.contains("?") ? "&" : "?") + "stringtype=unspecified";
        return new DriverManagerDataSource(url);
    }

    @PreDestroy
    public void stopPostgres() throws IOException {
        if (postgres != null) {
            postgres.close();
        }
    }
}
