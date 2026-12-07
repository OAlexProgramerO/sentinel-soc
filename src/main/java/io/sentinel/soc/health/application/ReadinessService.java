package io.sentinel.soc.health.application;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ReadinessService {

  private static final Logger LOGGER = LoggerFactory.getLogger(ReadinessService.class);
  private static final int VALIDATION_TIMEOUT_SECONDS = 2;

  private final DataSource dataSource;

  public ReadinessService(DataSource dataSource) {
    this.dataSource = dataSource;
  }

  public boolean isReady() {
    try (Connection connection = dataSource.getConnection()) {
      return connection.isValid(VALIDATION_TIMEOUT_SECONDS);
    } catch (SQLException exception) {
      LOGGER.warn(
          "Database readiness check failed exceptionType={}", exception.getClass().getName());
      return false;
    }
  }
}
