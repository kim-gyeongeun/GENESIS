package com.genesis.life;
import java.time.*;
public class CalendarDatesTest {
 static void check(boolean yes){if(!yes)throw new AssertionError();}
 public static void main(String[] args){
  ZoneId seoul=ZoneId.of("Asia/Seoul"), la=ZoneId.of("America/Los_Angeles");
  long utc=Instant.parse("2026-12-07T00:00:00Z").toEpochMilli();
  check(CalendarDates.date(utc,true,la).equals("2026-12-07"));
  check(CalendarDates.date(utc,false,la).equals("2026-12-06"));
  check(CalendarDates.time(utc,true,seoul).isEmpty());check(CalendarDates.time(utc,false,seoul).equals("09:00"));
  long[] a=CalendarDates.exportTimes("2026-12-07","",60,la);check(a[0]==utc&&a[1]-a[0]==86400000L);
  long[] t=CalendarDates.exportTimes("2026-12-07","09:00",120,seoul);check(t[0]==utc&&t[1]-t[0]==7200000L);
  try{CalendarDates.exportTimes("2026-02-30","09:00",60,seoul);throw new AssertionError();}catch(DateTimeException expected){}
  try{CalendarDates.exportTimes("2026-03-08","02:30",60,la);throw new AssertionError();}catch(IllegalArgumentException expected){}
  System.out.println("PASS: CalendarDates timed/all-day timezone, duration, invalid date and DST gap.");
 }
}
