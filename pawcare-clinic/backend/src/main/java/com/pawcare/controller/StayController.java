package com.pawcare.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.pawcare.model.RescheduleLog;
import com.pawcare.model.Stay;
import com.pawcare.service.StayService;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class StayController {
  private final StayService service;

  public StayController(StayService service) {
    this.service = service;
  }

  @GetMapping("/stays")
  public List<Stay> list(@RequestParam(required = false) String petName,
      @RequestParam(required = false) String status) {
    return service.list(petName, status);
  }

  @PostMapping("/stays")
  @ResponseStatus(HttpStatus.CREATED)
  public Stay create(@RequestBody JsonNode body) {
    requireObject(body);
    JsonNode nights = body.path("nights");
    if (!nights.isIntegralNumber() || !nights.canConvertToInt()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Số đêm phải là số nguyên từ 1 đến 30.");
    }
    return service.create(text(body, "petName"), text(body, "ownerName"),
        text(body, "kennelType"), text(body, "checkInDate"), nights.intValue());
  }

  @PostMapping("/stays/{id}/cancel")
  public Stay cancel(@PathVariable long id) {
    return service.cancel(id);
  }

  @PostMapping("/stays/{id}/reschedule")
  public StayService.RescheduleResult reschedule(@PathVariable long id, @RequestBody JsonNode body) {
    requireObject(body);
    return service.reschedule(id, text(body, "newDate"));
  }

  @GetMapping("/stays/{id}/history")
  public List<RescheduleLog> history(@PathVariable long id) {
    return service.history(id);
  }

  @PostMapping("/stays/{id}/complete")
  public Stay complete(@PathVariable long id, @RequestBody(required = false) JsonNode body) {
    if (body == null) {
      return service.complete(id, null);
    }
    requireObject(body);
    return service.complete(id, text(body, "loyaltyCode"));
  }

  @GetMapping("/reports/daily")
  public StayService.DailyReport report(@RequestParam(required = false) String date) {
    return service.report(date);
  }

  private static void requireObject(JsonNode body) {
    if (!body.isObject()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, "Nội dung yêu cầu phải là đối tượng JSON.");
    }
  }

  private static String text(JsonNode body, String field) {
    JsonNode value = body.path(field);
    if (value.isMissingNode() || value.isNull()) {
      return null;
    }
    if (!value.isTextual()) {
      throw new ApiException(HttpStatus.BAD_REQUEST, field + " phải là chuỗi ký tự.");
    }
    return value.textValue();
  }
}
