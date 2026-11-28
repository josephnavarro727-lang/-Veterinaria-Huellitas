package com.huellitas.veterinaria.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** En un ensayo todas las escrituras, incluso la creación del esquema, usan esta base en memoria. */
@Configuration
@Profile("ensayo")
public class EnsayoConfig {

    @Bean
    public HikariDataSource baseDeEnsayo() {
        HikariDataSource ds = new HikariDataSource();
        ds.setDriverClassName("org.h2.Driver");
        ds.setJdbcUrl("jdbc:h2:mem:ensayo;MODE=MSSQLServer;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000");
        ds.setUsername("sa");
        ds.setPassword("");
        return ds;
    }
}
