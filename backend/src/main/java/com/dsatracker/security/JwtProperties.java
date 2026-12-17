package com.dsatracker.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties("app.jwt")
public record JwtProperties(String secret, int expirationDays, boolean requireSecret) {}
