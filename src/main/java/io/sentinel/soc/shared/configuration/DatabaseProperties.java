package io.sentinel.soc.shared.configuration;

import jakarta.validation.constraints.NotBlank;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "sentinel.database")
public record DatabaseProperties(
    @NotBlank String url,
    @NotBlank String username,
    @NotBlank String password,
    @NotBlank String migrationUsername,
    @NotBlank String migrationPassword) {}
