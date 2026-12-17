package com.pawcare.service;

import com.pawcare.controller.ApiException;
import com.pawcare.model.KennelType;
import com.pawcare.model.RescheduleLog;
import com.pawcare.model.Stay;
import com.pawcare.model.StayStatus;
import com.pawcare.repository.BookingWriteGate;
import com.pawcare.repository.RescheduleLogRepository;
import com.pawcare.repository.StayRepository;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class StayService {
  private static final int CAPACITY_PER_TYPE = 4;
  private static final int MAX_RESCHEDULES = 2;
  private static final int MAX_DISCOUNT = 100_000;

  private final StayRepository stays;
  private final RescheduleLogRepository logs;
  private final BookingWriteGate bookingGate;
  private final LocalDate today;

  public StayService(StayRepository stays, RescheduleLogRepository logs,
      BookingWriteGate bookingGate, @Value("${pawcare.today}") String configuredToday) {
    this.stays = stays;
    this.logs = logs;
    this.bookingGate = bookingGate;
    today = parseDate(configuredToday, "Ngày hệ thống");
  }

  public List<Stay> list(String petName, String rawStatus) {
    StayStatus status = rawStatus == null ? null : parseStatus(rawStatus);
    return stays.search(petName == null ? "" : petName.strip(), status);
  }

  @Transactional
  public Stay create(String rawPetName, String rawOwnerName, String rawKennelType,
      String rawCheckInDate, int nights) {
    String petName = requireName(rawPetName, "Tên thú cưng");
    String ownerName = requireName(rawOwnerName, "Tên chủ nuôi");
    KennelType kennelType = parseKennelType(rawKennelType);
    LocalDate checkInDate = requireBookingDate(rawCheckInDate);
    if (nights < 1 || nights > 30) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Số đêm phải từ 1 đến 30.");
    }
    bookingGate.lockForTransaction();
    requireCapacity(checkInDate, kennelType);
    return stays.save(new Stay(petName, ownerName, kennelType, checkInDate, nights));
  }

  @Transactional
  public Stay cancel(long id) {
    bookingGate.lockForTransaction();
    Stay stay = requireBooked(id);
    stay.cancel();
    return stay;
  }

  @Transactional
  public RescheduleResult reschedule(long id, String rawNewDate) {
    bookingGate.lockForTransaction();
    Stay stay = requireBooked(id);
    LocalDate newDate = requireBookingDate(rawNewDate);
    if (newDate.equals(stay.getCheckInDate())) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Ngày mới phải khác ngày nhận hiện tại.");
    }
    long daysBefore = ChronoUnit.DAYS.between(today, stay.getCheckInDate());
    if (daysBefore < 0) {
      throw new ApiException(HttpStatus.CONFLICT, "Đơn đã quá ngày nhận chuồng.");
    }
    if (stay.getRescheduleCount() >= MAX_RESCHEDULES) {
      throw new ApiException(HttpStatus.CONFLICT, "Đơn đã đổi lịch đủ 2 lần.");
    }
    requireCapacity(newDate, stay.getKennelType());
    int fee = rescheduleFee(stay.getTotalPrice(), daysBefore);
    logs.save(new RescheduleLog(stay, newDate, (int) daysBefore, fee, today));
    stay.reschedule(newDate, fee);
    return new RescheduleResult(stay, fee, logs.findByStayIdOrderByIdAsc(id));
  }

  public List<RescheduleLog> history(long id) {
    requireStay(id);
    return logs.findByStayIdOrderByIdAsc(id);
  }

  @Transactional
  public Stay complete(long id, String loyaltyCode) {
    bookingGate.lockForTransaction();
    Stay stay = requireBooked(id);
    int discount = 0;
    if (loyaltyCode != null && !loyaltyCode.isBlank()) {
      if (!loyaltyCode.equals("PAW10") || stay.getNights() < 2) {
        throw new ApiException(HttpStatus.BAD_REQUEST,
            "Mã PAW10 chỉ áp dụng cho đơn từ 2 đêm. Kiểm tra mã hoặc để trống.");
      }
      discount = Math.min(MAX_DISCOUNT, (int) Math.round(stay.getTotalPrice() * 0.10));
    }
    stay.complete(discount);
    return stay;
  }

  public DailyReport report(String rawDate) {
    LocalDate date = parseDate(rawDate, "Ngày báo cáo");
    int smallUsed = 0;
    int largeUsed = 0;
    int completedCount = 0;
    long baseRevenue = 0;
    long totalFees = 0;
    long totalDiscount = 0;
    long netRevenue = 0;
    for (Stay stay : stays.findByCheckInDate(date)) {
      if (stay.getStatus() == StayStatus.BOOKED) {
        switch (stay.getKennelType()) {
          case SMALL -> smallUsed++;
          case LARGE -> largeUsed++;
        }
      } else if (stay.getStatus() == StayStatus.COMPLETED) {
        completedCount++;
        baseRevenue += stay.getTotalPrice();
        totalFees += stay.getTotalFee();
        totalDiscount += stay.getDiscount();
        netRevenue += stay.getFinalAmount();
      }
    }
    return new DailyReport(date, new Capacity(smallUsed), new Capacity(largeUsed),
        new Revenue(completedCount, baseRevenue, totalFees, totalDiscount, netRevenue));
  }

  private Stay requireStay(long id) {
    return stays.findById(id).orElseThrow(
        () -> new ApiException(HttpStatus.NOT_FOUND, "Không tìm thấy đơn lưu trú."));
  }

  private Stay requireBooked(long id) {
    Stay stay = requireStay(id);
    if (stay.getStatus() != StayStatus.BOOKED) {
      throw new ApiException(HttpStatus.CONFLICT, "Chỉ có thể thao tác với đơn BOOKED.");
    }
    return stay;
  }

  private void requireCapacity(LocalDate date, KennelType kennelType) {
    if (stays.countByCheckInDateAndKennelTypeAndStatus(date, kennelType, StayStatus.BOOKED)
        >= CAPACITY_PER_TYPE) {
      throw new ApiException(HttpStatus.CONFLICT, "Chuồng " + kennelType + " đã đầy vào " + date + ".");
    }
  }

  private LocalDate requireBookingDate(String rawDate) {
    LocalDate date = parseDate(rawDate, "Ngày nhận chuồng");
    if (date.isBefore(today)) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Ngày nhận chuồng không được trước " + today + ".");
    }
    return date;
  }

  private static LocalDate parseDate(String rawDate, String field) {
    if (rawDate != null && rawDate.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}")) {
      try {
        LocalDate date = LocalDate.parse(rawDate);
        if (date.getYear() > 0) {
          return date;
        }
      } catch (DateTimeParseException ignored) {
        // Return the same client error for invalid calendar dates and invalid formats.
      }
    }
    throw new ApiException(HttpStatus.BAD_REQUEST, field + " phải là ngày hợp lệ dạng YYYY-MM-DD.");
  }

  private static int rescheduleFee(int totalPrice, long daysBefore) {
    if (daysBefore == 0) {
      return (int) Math.round(totalPrice * 0.30);
    }
    if (daysBefore <= 2) {
      return (int) Math.round(totalPrice * 0.15);
    }
    return 0;
  }

  private static String requireName(String raw, String field) {
    String name = raw == null ? "" : raw.strip();
    if (name.isEmpty() || name.codePointCount(0, name.length()) > 100) {
      throw new ApiException(HttpStatus.BAD_REQUEST, field + " phải có từ 1 đến 100 ký tự.");
    }
    return name;
  }

  private static StayStatus parseStatus(String value) {
    try {
      return StayStatus.valueOf(value);
    } catch (IllegalArgumentException exception) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Trạng thái phải là BOOKED, CANCELLED hoặc COMPLETED.");
    }
  }

  private static KennelType parseKennelType(String value) {
    try {
      return KennelType.valueOf(value == null ? "" : value);
    } catch (IllegalArgumentException exception) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Loại chuồng phải là SMALL hoặc LARGE.");
    }
  }

  public record RescheduleResult(Stay stay, int fee, List<RescheduleLog> history) {}
  public record DailyReport(LocalDate date, Capacity small, Capacity large, Revenue revenue) {}
  public record Revenue(int completedCount, long baseRevenue, long totalFees, long totalDiscount,
                        long netRevenue) {}

  public record Capacity(int used, int remaining, int total) {
    Capacity(int used) {
      this(used, CAPACITY_PER_TYPE - used, CAPACITY_PER_TYPE);
    }
  }
}
