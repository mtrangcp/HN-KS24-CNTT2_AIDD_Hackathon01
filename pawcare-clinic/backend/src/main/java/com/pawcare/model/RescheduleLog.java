package com.pawcare.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDate;

@Entity
@Table(name = "reschedule_logs")
public class RescheduleLog {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "stay_id", nullable = false)
  private Stay stay;
  @Column(nullable = false)
  private LocalDate oldDate;
  @Column(nullable = false)
  private LocalDate newDate;
  @Column(nullable = false)
  private int daysBefore;
  @Column(nullable = false)
  private int fee;
  @Column(nullable = false)
  private LocalDate performedOn;

  protected RescheduleLog() {}

  public RescheduleLog(Stay stay, LocalDate newDate, int daysBefore, int fee, LocalDate performedOn) {
    this.stay = stay;
    oldDate = stay.getCheckInDate();
    this.newDate = newDate;
    this.daysBefore = daysBefore;
    this.fee = fee;
    this.performedOn = performedOn;
  }

  public LocalDate getOldDate() { return oldDate; }
  public LocalDate getNewDate() { return newDate; }
  public int getDaysBefore() { return daysBefore; }
  public int getFee() { return fee; }
  public LocalDate getPerformedOn() { return performedOn; }
}
