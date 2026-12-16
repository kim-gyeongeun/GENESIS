package com.genesis.life;

import android.content.Context;
import android.content.Intent;
import android.database.Cursor;
import android.provider.CalendarContract;
import org.json.JSONArray;
import org.json.JSONObject;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;

final class DeviceCalendar {
    static JSONObject upcoming(Context context, int days) throws Exception {
        ZoneId zone = ZoneId.systemDefault();
        LocalDate today = LocalDate.now(zone), end = today.plusDays(days);
        // Pad UTC/local boundaries for all-day events, then filter by their actual displayed start date.
        long from = Math.min(today.atStartOfDay(zone).toInstant().toEpochMilli(), today.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli());
        long to = Math.max(end.atStartOfDay(zone).toInstant().toEpochMilli(), end.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli());
        String[] fields = {CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.ALL_DAY, CalendarContract.Instances.STATUS};
        JSONArray events = new JSONArray(); boolean truncated = false;
        try (Cursor cursor = CalendarContract.Instances.query(context.getContentResolver(), fields, from, to)) {
            if (cursor == null) throw new IllegalStateException("Calendar unavailable");
            while (cursor.moveToNext()) {
                if (!cursor.isNull(3) && cursor.getInt(3) == CalendarContract.Events.STATUS_CANCELED) continue;
                long start = cursor.getLong(1); boolean allDay = cursor.getInt(2) == 1;
                String date = CalendarDates.date(start, allDay, zone);
                if (date.compareTo(today.toString()) < 0 || date.compareTo(end.toString()) >= 0) continue;
                String title = cursor.getString(0);
                if (title == null || title.trim().isEmpty()) title = "제목 없는 일정";
                title = title.trim();
                if (events.length() == 200) { truncated = true; break; }
                JSONObject item = new JSONObject();
                item.put("title", title.substring(0, Math.min(title.length(), 300)));
                item.put("date", date); item.put("time", CalendarDates.time(start, allDay, zone));
                events.put(item);
            }
        }
        return new JSONObject().put("events", events).put("truncated", truncated);
    }
    static Intent createIntent(String title, String date, String time, int minutes) {
        long[] bounds = CalendarDates.exportTimes(date, time, minutes, ZoneId.systemDefault());
        return new Intent(Intent.ACTION_INSERT, CalendarContract.Events.CONTENT_URI)
            .putExtra(CalendarContract.Events.TITLE, title)
            .putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, bounds[0])
            .putExtra(CalendarContract.EXTRA_EVENT_END_TIME, bounds[1])
            .putExtra(CalendarContract.EXTRA_EVENT_ALL_DAY, time.isEmpty());
    }
}
