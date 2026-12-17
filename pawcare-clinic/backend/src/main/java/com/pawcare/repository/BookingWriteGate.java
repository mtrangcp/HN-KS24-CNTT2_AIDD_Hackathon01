package com.pawcare.repository;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

@Component
public class BookingWriteGate implements ApplicationRunner {
  private final JdbcTemplate jdbc;

  public BookingWriteGate(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void run(ApplicationArguments arguments) {
    jdbc.update("INSERT INTO booking_write_lock (id) VALUES (1) ON DUPLICATE KEY UPDATE id = 1");
    jdbc.update("""
        UPDATE stays SET final_amount = total_price + total_fee - discount
        WHERE status = 'COMPLETED' AND final_amount IS NULL
        """);
  }

  public void lockForTransaction() {
    // Acquire before reading any bookings; MySQL holds the row lock until commit or rollback.
    jdbc.queryForObject("SELECT id FROM booking_write_lock WHERE id = 1 FOR UPDATE", Integer.class);
  }
}
