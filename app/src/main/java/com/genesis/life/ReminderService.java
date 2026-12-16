package com.genesis.life;

import android.app.*;
import android.app.job.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.os.Build;
import android.Manifest;
import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.concurrent.*;

/** Inexact periodic checks; only reads the encrypted app state. */
public class ReminderService extends JobService {
    static final int JOB=1301;
    private static final String CHANNEL="genesis_reminders_v1", LOG="genesis_notification_log_v1";
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private volatile Future<?> running;
    private volatile JobParameters active;

    static JSONObject state(Context c) {
        try { return new JSONObject(MainActivity.getSecureValue(c,"genesis.life.v1")); }
        catch(Exception e){return null;}
    }
    static boolean isScheduled(Context c) {
        JobScheduler j=c.getSystemService(JobScheduler.class); return j!=null&&j.getPendingJob(JOB)!=null;
    }
    static void refresh(Context c) { JSONObject s=state(c); refresh(c,s==null?"{}":s.toString()); }
    static synchronized void refresh(Context c,String raw) {
        try {
            JSONObject cfg=ReminderPlan.config(new JSONObject(raw));
            JobScheduler j=c.getSystemService(JobScheduler.class); if(j==null)return;
            if(!cfg.optBoolean("reminders")&&!cfg.optBoolean("brief")) {
                j.cancel(JOB); NotificationManager nm=c.getSystemService(NotificationManager.class); if(nm!=null)nm.cancelAll(); return;
            }
            if(j.getPendingJob(JOB)==null)j.schedule(new JobInfo.Builder(JOB,new ComponentName(c,ReminderService.class))
                    .setPeriodic(15*60*1000L).setPersisted(true).build());
        } catch(Exception ignored) { }
    }
    static boolean allowed(Context c) {
        NotificationManager n=c.getSystemService(NotificationManager.class);
        return n!=null&&(Build.VERSION.SDK_INT<33||c.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)==PackageManager.PERMISSION_GRANTED)
                &&n.areNotificationsEnabled()&&(n.getNotificationChannel(CHANNEL)==null||n.getNotificationChannel(CHANNEL).getImportance()!=NotificationManager.IMPORTANCE_NONE);
    }
    static boolean post(Context c,int id,String title,String body) {
        if(!allowed(c))return false;
        try {
            NotificationManager n=c.getSystemService(NotificationManager.class);
            NotificationChannel channel=new NotificationChannel(CHANNEL,"일정 및 브리핑",NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("일정, 할 일, 하루 브리핑");channel.setLockscreenVisibility(Notification.VISIBILITY_PRIVATE);n.createNotificationChannel(channel);
            Intent i=new Intent(c,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
            PendingIntent pi=PendingIntent.getActivity(c,0,i,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
            Notification notification=new Notification.Builder(c,CHANNEL).setSmallIcon(R.drawable.ic_notification).setContentTitle(title).setContentText(body)
                    .setStyle(new Notification.BigTextStyle().bigText(body)).setVisibility(Notification.VISIBILITY_PRIVATE).setContentIntent(pi).setAutoCancel(true).build();
            n.notify(id,notification);return true;
        } catch(Exception e){return false;}
    }
    static boolean test(Context c){return post(c,1300,"GENESIS 테스트 알림","알림이 정상적으로 표시돼요.");}
    private static String hash(String value) throws Exception {
        byte[] bytes=MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
        StringBuilder s=new StringBuilder();for(byte b:bytes)s.append(String.format(java.util.Locale.US,"%02x",b&255));return s.toString();
    }
    private boolean sendOnce(SharedPreferences log,String key,String title,String body) throws Exception {
        String h=hash(key);if(log.contains(h)||Thread.currentThread().isInterrupted())return false;
        if(!post(this,0x10000000|(h.hashCode()&0x0fffffff),title,body))return false;
        log.edit().putLong(h,System.currentTimeMillis()).commit();return true;
    }
    @Override public boolean onStartJob(JobParameters p) {
        active=p;
        running=worker.submit(()->{try{check();}catch(Exception ignored){}finally{new android.os.Handler(getMainLooper()).post(()->{if(active==p){active=null;jobFinished(p,false);}});}});
        return true;
    }
    @Override public boolean onStopJob(JobParameters p) { if(active==p){active=null;Future<?> f=running;if(f!=null)f.cancel(true);}return true; }
    @Override public void onDestroy(){worker.shutdownNow();super.onDestroy();}
    private void check() throws Exception {
        if(!allowed(this))return;
        JSONObject s=state(this);if(s==null)return;
        ReminderPlan.Plan plan=ReminderPlan.build(s,LocalDateTime.now());
        SharedPreferences log=getSharedPreferences(LOG,MODE_PRIVATE);
        SharedPreferences.Editor cleanup=log.edit();long oldest=System.currentTimeMillis()-32L*86400000L;
        for(Map.Entry<String,?> e:log.getAll().entrySet())if(e.getValue() instanceof Long&&(Long)e.getValue()<oldest)cleanup.remove(e.getKey());cleanup.apply();
        int sent=0;
        for(ReminderPlan.Notice notice:plan.reminders){
            if(sent>=10)break;
            if(log.contains(hash(notice.key)))continue;
            if(Thread.currentThread().isInterrupted())return;
            JSONObject latest=state(this);if(latest==null||!ReminderPlan.config(latest).optBoolean("reminders"))break;
            // Confirm the record still exists and is due before sending.
            for(ReminderPlan.Notice current:ReminderPlan.build(latest,LocalDateTime.now()).reminders)
                if(current.key.equals(notice.key)){if(sendOnce(log,current.key,current.title,current.body))sent++;break;}
        }
        String key="brief:"+plan.day;
        if(!plan.brief||log.contains(hash(key))||Thread.currentThread().isInterrupted())return;
        String body=plan.summary(), title="오늘의 브리핑";
        if(plan.ai) {
            // Only numeric aggregates are sent; no titles, memories, chat, or expenses.
            String advice=aiAdvice(s,plan);
            if(advice!=null){body=body+"\n"+advice;title="오늘의 AI 브리핑";}
        }
        // Respect changes while a network request was running.
        JSONObject latest=state(this);if(latest==null||Thread.currentThread().isInterrupted())return;
        ReminderPlan.Plan current=ReminderPlan.build(latest,LocalDateTime.now());
        if(!current.brief||!current.day.equals(plan.day))return;
        if(!current.ai||!current.summary().equals(plan.summary())||current.high!=plan.high||current.minutes!=plan.minutes){body=current.summary();title="오늘의 브리핑";}
        sendOnce(log,key,title,body);
    }
    private String aiAdvice(JSONObject s,ReminderPlan.Plan p) {
        String api=MainActivity.readApiKey(this),model=s.optString("model");
        if(api.isEmpty()||!model.matches("[A-Za-z0-9._-]{1,100}"))return null;
        HttpURLConnection connection=null;
        try {
            String prompt="한국어로 오늘의 시간 관리 조언을 2문장, 100자 이내로 작성해. 수치 외의 정보는 추정하지 마. 오늘 일정 "+p.todayEvents+", 오늘 마감 "+p.dueTasks+", 높은 중요도 마감 "+p.high+", 오늘 마감 예상 소요 분 "+p.minutes+", 기한 경과 "+p.overdue+", 미완료 "+p.open;
            JSONObject request=new JSONObject().put("contents",new JSONArray().put(new JSONObject().put("role","user").put("parts",new JSONArray().put(new JSONObject().put("text",prompt))))).put("generationConfig",new JSONObject().put("maxOutputTokens",1024).put("temperature",0.2));
            connection=(HttpURLConnection)new URL("https://generativelanguage.googleapis.com/v1beta/models/"+model+":generateContent").openConnection();
            connection.setInstanceFollowRedirects(false);connection.setConnectTimeout(7000);connection.setReadTimeout(12000);connection.setRequestMethod("POST");connection.setDoOutput(true);connection.setRequestProperty("Content-Type","application/json");connection.setRequestProperty("x-goog-api-key",api);
            try(OutputStream out=connection.getOutputStream()){out.write(request.toString().getBytes(StandardCharsets.UTF_8));}
            if(connection.getResponseCode()!=200)return null;
            ByteArrayOutputStream buffer=new ByteArrayOutputStream();try(InputStream in=connection.getInputStream()){byte[] b=new byte[2048];int count;while((count=in.read(b))!=-1){if(Thread.currentThread().isInterrupted()||buffer.size()+count>65536)return null;buffer.write(b,0,count);}}
            JSONArray parts=new JSONObject(buffer.toString("UTF-8")).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts");StringBuilder result=new StringBuilder();
            for(int i=0;i<parts.length();i++){JSONObject part=parts.getJSONObject(i);if(!part.optBoolean("thought"))result.append(part.optString("text"));}
            String text=result.toString().trim();return text.isEmpty()?null:text.substring(0,Math.min(400,text.length()));
        }catch(Exception e){return null;}finally{if(connection!=null)connection.disconnect();}
    }
}
