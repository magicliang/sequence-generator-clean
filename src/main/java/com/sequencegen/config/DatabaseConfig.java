package com.sequencegen.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.jdbc.DataSourceBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

/**
 * Database configuration for dual-database setup
 * Supports primary/secondary database failover
 */
@Configuration
public class DatabaseConfig {

    public static final String PRIMARY_DB = "primary";
    public static final String SECONDARY_DB = "secondary";

    @Bean(name = "primaryDataSource")
    @Primary
    @ConfigurationProperties(prefix = "spring.datasource.primary")
    public DataSource primaryDataSource() {
        return DataSourceBuilder.create()
                .type(HikariDataSource.class)
                .build();
    }

    @Bean(name = "secondaryDataSource")
    @ConfigurationProperties(prefix = "spring.datasource.secondary")
    public DataSource secondaryDataSource() {
        return DataSourceBuilder.create()
                .type(HikariDataSource.class)
                .build();
    }

    @Bean(name = "routingDataSource")
    public DataSource routingDataSource(
            @Qualifier("primaryDataSource") DataSource primaryDataSource,
            @Qualifier("secondaryDataSource") DataSource secondaryDataSource) {
        
        DynamicDataSource routingDataSource = new DynamicDataSource();
        
        Map<Object, Object> dataSourceMap = new HashMap<>();
        dataSourceMap.put(PRIMARY_DB, primaryDataSource);
        dataSourceMap.put(SECONDARY_DB, secondaryDataSource);
        
        routingDataSource.setTargetDataSources(dataSourceMap);
        routingDataSource.setDefaultTargetDataSource(primaryDataSource);
        
        return routingDataSource;
    }

    /**
     * Dynamic data source for database switching
     */
    public static class DynamicDataSource extends AbstractRoutingDataSource {
        
        private static final ThreadLocal<String> currentDataSource = new ThreadLocal<>();
        
        public static void setDataSource(String dataSource) {
            currentDataSource.set(dataSource);
        }
        
        public static String getDataSource() {
            return currentDataSource.get();
        }
        
        public static void clearDataSource() {
            currentDataSource.remove();
        }
        
        @Override
        protected Object determineCurrentLookupKey() {
            return getDataSource();
        }
    }
}