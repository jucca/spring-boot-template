package com.example.storage.jpa;

import jakarta.persistence.EntityManager;

import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import com.querydsl.jpa.impl.JPAQueryFactory;

@AutoConfiguration
@ComponentScan("com.example.storage.jpa")
@EnableJpaRepositories(basePackages = {
        "com.example.storage.jpa",
        "org.springframework.modulith.events.jpa"
})
@EntityScan(basePackages = {
        "com.example.storage.jpa",
        "org.springframework.modulith.events.jpa"
})
public class JpaConfig {

    @Bean
    JPAQueryFactory jpaQueryFactory(EntityManager em) {
        return new JPAQueryFactory(em);
    }
}
