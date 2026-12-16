"""Calendar UI with simulated native provider. Does not access an OS calendar."""
from pathlib import Path
from playwright.sync_api import sync_playwright
import os
root=Path(__file__).resolve().parents[1]
html=(root/'app/src/main/assets/index.html').read_text()
stub='''<script>Object.defineProperty(window,'localStorage',{value:{getItem:k=>null,setItem(){},removeItem(){}}});window.GenesisNative={store:{},allowed:false,requests:0,hasApiKey(){return false},getSecureValue(k){return this.store[k]??null},setSecureValue(k,v){if(this.fail)return false;this.store[k]=v;return true},calendarAllowed(){return this.allowed},requestCalendarPermission(){this.requests++},readCalendar(id,days){this.days=days;let events=[{title:'팀 회의',date:'2026-12-07',time:'15:00'},{title:'팀 회의',date:'2026-12-07',time:'15:00'},{title:'<외부> 종일 일정',date:'2026-12-08',time:''},{title:'잘못된 일정',date:'bad',time:''}];setTimeout(()=>window.nativeCalendarReply(id,1,JSON.stringify({events,truncated:false})),10);return true},exportCalendar(id,...args){this.exportArgs=args;setTimeout(()=>window.nativeCalendarReply(id,2,'캘린더에서 내용을 확인하고 직접 저장해 주세요.'),10);return true}};</script>'''
with sync_playwright() as p:
 b=p.chromium.launch(executable_path=os.getenv('CHROMIUM_PATH','/usr/bin/chromium'),args=['--no-sandbox']); page=b.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True);errors=[];page.on('pageerror',lambda e:errors.append(str(e)))
 page.set_content(html.replace('<head>','<head>'+stub,1))
 page.get_by_role('button',name='라이프',exact=True).click();page.get_by_role('button',name='일정',exact=True).click();page.get_by_role('button',name='캘린더 연동',exact=True).click()
 assert page.locator('#calendarRead').is_disabled();page.get_by_role('button',name='캘린더 권한 설정').click();assert page.evaluate('GenesisNative.requests')==1
 page.evaluate('GenesisNative.allowed=true;window.refreshCalendarPermission()');assert page.locator('#calendarRead').is_enabled()
 page.locator('#calendarDays').select_option('7');page.locator('#calendarRead').click();page.get_by_text('새 일정 2개',exact=False).wait_for();assert page.evaluate('GenesisNative.days')==7;assert page.locator('.calendarChoice:checked').count()==0
 page.locator('.calendarChoice').first.check();page.evaluate('GenesisNative.fail=true');page.get_by_role('button',name='선택 일정 가져오기').click();assert page.evaluate('state.events.length')==0
 page.evaluate('GenesisNative.fail=false');page.get_by_role('button',name='선택 일정 가져오기').click();page.get_by_text('팀 회의',exact=True).wait_for();assert page.evaluate('state.events.length')==1;assert page.evaluate("JSON.parse(GenesisNative.store['genesis.life.v1']).events.length")==1
 page.get_by_role('button',name='캘린더 연동',exact=True).click();page.locator('#calendarRead').click();page.get_by_text('새 일정 1개',exact=False).wait_for();assert page.locator('.calendarChoice').count()==1
 page.locator('.calendarChoice').first.check();page.get_by_role('button',name='선택 일정 가져오기').click();assert page.evaluate('state.events.length')==2
 page.get_by_role('button',name='캘린더 연동',exact=True).click();page.get_by_role('button',name='내보낼 일정 선택').click();page.locator('#calendarDuration').select_option('120');page.get_by_role('button',name='캘린더 앱 열기').click();page.get_by_text('캘린더에서 내용을 확인하고 직접 저장해 주세요.').wait_for();assert page.evaluate('GenesisNative.exportArgs')==['팀 회의','2026-12-07','15:00',120]
 page.locator('#calendarExportSelect').select_option('1');assert page.locator('#calendarDurationField').is_hidden();page.get_by_role('button',name='캘린더 앱 열기').click();page.wait_for_timeout(50);assert page.evaluate('GenesisNative.exportArgs')[:3]==['<외부> 종일 일정','2026-12-08','']
 page.get_by_role('button',name='돌아가기').click();page.locator('#calendarRead').click();page.get_by_text('새 일정 0개',exact=False).wait_for();page.evaluate("document.getElementById('toast').style.display='none'");page.screenshot(path='/tmp/GENESIS_v1.4_calendar.png')
 assert not errors,errors;b.close();print('PASS: calendar permission UI, selection, duplicate filtering, failed-save rollback, persistence, timed/all-day export handoff, no JS errors. Native provider simulated.')
