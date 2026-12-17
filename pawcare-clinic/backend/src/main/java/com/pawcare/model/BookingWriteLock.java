package com.pawcare.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "booking_write_lock")
public class BookingWriteLock {
  @Id
  private Integer id;

  protected BookingWriteLock() {}
}
