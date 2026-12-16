package com.genesis.life;
import java.time.*;
import org.json.*;
public class ReminderPlanTest {
    static JSONObject event(String id,String date,String time){return new JSONObject().put("id",id).put("date",date).put("time",time).put("title",id);}
    static JSONObject task(String id,String date,boolean done){return event(id,date,"").put("done",done).put("importance",3).put("minutes",45);}
    static void check(boolean condition,String what){if(!condition)throw new AssertionError(what);}
    static boolean has(ReminderPlan.Plan plan,String prefix){return plan.reminders.stream().anyMatch(x->x.key.startsWith(prefix));}
    public static void main(String[] args){
        JSONObject cfg=new JSONObject().put("reminders",true).put("brief",true).put("ai",true).put("lead",60).put("briefTime","08:00");
        JSONObject state=new JSONObject().put("notifications",cfg).put("events",new JSONArray().put(event("morning","2026-12-06","09:00")).put(event("allDay","2026-12-06","")).put(event("past","2026-12-06","06:00")).put(event("night","2026-12-07","00:15")).put(event("bad","bad","10:00"))).put("tasks",new JSONArray().put(task("due","2026-12-06",false)).put(task("done","2026-12-06",true)).put(task("old","2026-12-05",false)).put(task("future","2026-12-07",false)).put(task("undated","",false)));
        ReminderPlan.Plan early=ReminderPlan.build(state,LocalDateTime.parse("2026-12-06T07:59"));check(!early.brief&&early.reminders.isEmpty(),"before start");
        ReminderPlan.Plan now=ReminderPlan.build(state,LocalDateTime.parse("2026-12-06T08:00"));
        check(now.brief&&now.ai,"brief opt-in");check(now.reminders.size()==3,"event, all day, due task only");check(has(now,"event:morning:")&&has(now,"event-day:allDay:")&&has(now,"task:due:"),"expected notices");
        check(now.todayEvents==3&&now.dueTasks==1&&now.overdue==1&&now.high==1&&now.minutes==45&&now.open==4,"aggregates");
        check(has(ReminderPlan.build(state,LocalDateTime.parse("2026-12-06T23:30")),"event:night:"),"cross-midnight lead");
        check(!has(ReminderPlan.build(state,LocalDateTime.parse("2026-12-06T09:16")),"event:morning:"),"late expiry");
        cfg.put("lead",30);check(!has(ReminderPlan.build(state,LocalDateTime.parse("2026-12-06T08:15")),"event:morning:"),"lead change");
        cfg.put("reminders",false);check(ReminderPlan.build(state,LocalDateTime.parse("2026-12-06T08:00")).reminders.isEmpty(),"disabled");
        cfg.put("brief",false);check(!ReminderPlan.build(state,LocalDateTime.parse("2026-12-06T08:00")).ai,"AI requires brief");
        check(!ReminderPlan.build(new JSONObject(),LocalDateTime.now()).brief,"default opt-out");
        System.out.println("PASS: ReminderPlan date/lead/midnight/completed/overdue/opt-in/aggregate cases (JVM with JSON fixtures).");
    }
}
