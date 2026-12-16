package com.genesis.life;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;

/** Date conversions independent of Android, covered by JVM tests. */
final class CalendarDates {
    static String date(long millis, boolean allDay, ZoneId zone) {
        return Instant.ofEpochMilli(millis).atZone(allDay ? ZoneOffset.UTC : zone).toLocalDate().toString();
    }
    static String time(long millis, boolean allDay, ZoneId zone) {
        return allDay ? "" : Instant.ofEpochMilli(millis).atZone(zone).format(DateTimeFormatter.ofPattern("HH:mm"));
    }
    static long[] exportTimes(String date, String time, int minutes, ZoneId zone) {
        if (date == null || !date.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}") || time == null) throw new IllegalArgumentException();
        LocalDate d = LocalDate.parse(date);
        if (time.isEmpty()) return new long[]{d.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(), d.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()};
        if (!time.matches("[0-9]{2}:[0-9]{2}") || minutes < 15 || minutes > 480) throw new IllegalArgumentException();
        LocalDateTime local = LocalDateTime.of(d, LocalTime.parse(time));
        if (zone.getRules().getValidOffsets(local).isEmpty()) throw new IllegalArgumentException("Nonexistent local time");
        long begin = local.atZone(zone).toInstant().toEpochMilli();
        return new long[]{begin, begin + minutes * 60000L};
    }
}
