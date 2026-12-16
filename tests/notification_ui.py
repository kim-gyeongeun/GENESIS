"""Notification settings UI and simulated native bridge. No OS notifications sent."""
from pathlib import Path
from playwright.sync_api import sync_playwright
import os
root=Path(__file__).resolve().parents[1]
html=(root/'app/src/main/assets/index.html').read_text()
stub='''<script>window.testStore={};Object.defineProperty(window,'localStorage',{value:{getItem:k=>window.testStore[k]??null,setItem:(k,v)=>window.testStore[k]=v,removeItem:k=>delete window.testStore[k]}});window.GenesisNative={store:{},allowed:false,requested:0,tested:0,hasApiKey(){return false},getSecureValue(k){return this.store[k]??null},setSecureValue(k,v){this.store[k]=v;return true},startBackup(){return true},startRestore(){return true},notificationsAllowed(){return this.allowed},requestNotifications(){this.requested++},testNotification(){this.tested++;return this.allowed},remindersScheduled(){return true}};</script>'''
with sync_playwright() as p:
 b=p.chromium.launch(executable_path=os.getenv('CHROMIUM_PATH','/usr/bin/chromium'),args=['--no-sandbox']); page=b.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True);errors=[];page.on('pageerror',lambda e:errors.append(str(e)))
 page.set_content(html.replace('<head>','<head>'+stub,1))
 def open_settings():
  page.get_by_role('button',name='설정',exact=True).click();page.get_by_role('button',name='알림 설정',exact=True).click()
 open_settings();assert not page.locator('#notifyReminders').is_checked();assert not page.locator('#notifyAI').is_checked()
 page.get_by_role('button',name='알림 권한 설정').click();assert page.evaluate('GenesisNative.requested')==1
 page.get_by_role('button',name='테스트 알림').click();assert page.evaluate('GenesisNative.tested')==1
 page.evaluate('GenesisNative.allowed=true;window.refreshNotificationStatus()');page.get_by_text('기기 알림 허용됨').wait_for()
 page.locator('#notifyAI').check();page.get_by_role('button',name='알림 설정 저장').click();page.get_by_text('하루 브리핑을 먼저 켜 주세요.').wait_for()
 page.locator('#notifyBrief').check();page.locator('#notifyReminders').check();page.locator('#notifyLead').select_option('120');page.locator('#notifyTime').fill('07:30');page.get_by_role('button',name='알림 설정 저장').click();page.get_by_text('알림 설정을 저장했어요.').wait_for()
 assert page.evaluate("JSON.parse(GenesisNative.store['genesis.life.v1']).notifications")=={'reminders':True,'brief':True,'ai':True,'lead':120,'briefTime':'07:30'}
 page.get_by_role('button',name='알림 설정',exact=True).click();assert page.locator('#notifyAI').is_checked();assert page.locator('#notifyTime').input_value()=='07:30'
 page.evaluate("document.getElementById('toast').style.display='none'");page.screenshot(path='/tmp/genesis14_notifications.png')
 page.get_by_role('button',name='테스트 알림').click();page.get_by_text('테스트 알림을 보냈어요.').wait_for()
 assert not errors,errors;b.close();print('PASS: notification settings UI, opt-in, time/lead, persistence, simulated permission and test notification callbacks.')
