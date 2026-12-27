package io.sentinel.soc.health.application;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;

class ReadinessServiceTest {

  @Test
  void isReadyWhenTheDatabaseConnectionIsValid() throws SQLException {
    DataSource dataSource = mock(DataSource.class);
    Connection connection = mock(Connection.class);
    when(dataSource.getConnection()).thenReturn(connection);
    when(connection.isValid(2)).thenReturn(true);

    assertThat(new ReadinessService(dataSource).isReady()).isTrue();
  }

  @Test
  void isNotReadyWhenTheDatabaseConnectionIsInvalid() throws SQLException {
    DataSource dataSource = mock(DataSource.class);
    Connection connection = mock(Connection.class);
    when(dataSource.getConnection()).thenReturn(connection);
    when(connection.isValid(2)).thenReturn(false);

    assertThat(new ReadinessService(dataSource).isReady()).isFalse();
  }

  @Test
  void isNotReadyWhenTheDatabaseCannotBeReached() throws SQLException {
    DataSource dataSource = mock(DataSource.class);
    when(dataSource.getConnection()).thenThrow(new SQLException("sensitive connection detail"));

    assertThat(new ReadinessService(dataSource).isReady()).isFalse();
  }

  @Test
  void isNotReadyWhenTheDatabaseValidationCheckFails() throws SQLException {
    DataSource dataSource = mock(DataSource.class);
    Connection connection = mock(Connection.class);
    when(dataSource.getConnection()).thenReturn(connection);
    when(connection.isValid(2)).thenThrow(new SQLException("sensitive validation detail"));

    assertThat(new ReadinessService(dataSource).isReady()).isFalse();
  }
}
