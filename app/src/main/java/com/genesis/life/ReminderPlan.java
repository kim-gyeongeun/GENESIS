package com.genesis.life;

import java.time.*;
import java.util.ArrayList;
import java.util.List;
import org.json.*;

/** Pure scheduling policy, using the device's local time zone. */
final class ReminderPlan {
    static final class Notice {
        final String key, title, body;
        Notice(String key, String title, String body) { this.key=key; this.title=title; this.body=body; }
    }
    static final class Plan {
        final List<Notice> reminders = new ArrayList<>();
        boolean brief, ai;
        int todayEvents, dueTasks, overdue, high, minutes, open;
        String day;
        String summary() { return "오늘 일정 " + todayEvents + "개 · 오늘 마감 " + dueTasks + "개 · 기한 경과 " + overdue + "개 · 남은 할 일 " + open + "개"; }
    }
    static JSONObject config(JSONObject state) {
        JSONObject cfg=state.optJSONObject("notifications");
        return cfg==null?new JSONObject():cfg;
    }
    static LocalTime time(String value, LocalTime fallback) {
        try { return LocalTime.parse(value); } catch(Exception e) { return fallback; }
    }
    static LocalDate date(String value) {
        try { return LocalDate.parse(value); } catch(Exception e) { return null; }
    }
    static Plan build(JSONObject state, LocalDateTime now) {
        Plan plan=new Plan(); LocalDate today=now.toLocalDate(); plan.day=today.toString();
        JSONObject cfg=config(state);
        boolean reminders=cfg.optBoolean("reminders",false);
        int lead=cfg.optInt("lead",60); if(lead!=30&&lead!=60&&lead!=120)lead=60;
        LocalTime start=time(cfg.optString("briefTime"),LocalTime.of(8,0));
        boolean dueTime=!now.toLocalTime().isBefore(start);
        plan.brief=cfg.optBoolean("brief",false)&&dueTime;
        plan.ai=plan.brief&&cfg.optBoolean("ai",false);
        JSONArray events=state.optJSONArray("events"), tasks=state.optJSONArray("tasks");
        if(events!=null)for(int i=0;i<events.length();i++) {
            JSONObject e=events.optJSONObject(i); if(e==null)continue;
            LocalDate day=date(e.optString("date")); if(day==null)continue;
            if(day.equals(today))plan.todayEvents++;
            String id=e.optString("id"), title=e.optString("title").trim();
            if(!reminders||id.isEmpty()||title.isEmpty())continue;
            LocalTime t=time(e.optString("time"),null);
            if(t==null) {
                if(day.equals(today)&&dueTime)plan.reminders.add(new Notice("event-day:"+id+":"+day,"오늘 일정",title));
            } else {
                LocalDateTime at=day.atTime(t);
                if(!now.isBefore(at.minusMinutes(lead))&&!now.isAfter(at.plusMinutes(15))) {
                    plan.reminders.add(new Notice("event:"+id+":"+at,"일정 알림",title+" · "+day+" "+t));
                }
            }
        }
        if(tasks!=null)for(int i=0;i<tasks.length();i++) {
            JSONObject t=tasks.optJSONObject(i); if(t==null||t.optBoolean("done"))continue;
            plan.open++;
            LocalDate day=date(t.optString("date"));
            if(day!=null&&day.isBefore(today))plan.overdue++;
            if(day==null||!day.equals(today))continue;
            plan.dueTasks++;
            if(t.optInt("importance",2)==3)plan.high++;
            plan.minutes+=Math.max(1,Math.min(240,t.optInt("minutes",30)));
            String id=t.optString("id"), title=t.optString("title").trim();
            if(reminders&&dueTime&&!id.isEmpty()&&!title.isEmpty())plan.reminders.add(new Notice("task:"+id+":"+day,"오늘 마감",title));
        }
        return plan;
    }
}
