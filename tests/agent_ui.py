"""v1.5 real Chromium UI + storage stub; no Gemini calls."""
from pathlib import Path
from playwright.sync_api import sync_playwright
import os,json
ROOT=Path(__file__).resolve().parents[1]
html=(ROOT/'app/src/main/assets/index.html').read_text()
stub='''<script>Object.defineProperty(window,'localStorage',{value:{getItem:k=>null,setItem(){},removeItem(){}}});window.GenesisNative={store:{},hasApiKey(){return false},getSecureValue(k){return this.store[k]??null},setSecureValue(k,v){if(this.fail)return false;this.store[k]=v;return true}};</script>'''
with sync_playwright() as p:
 b=p.chromium.launch(executable_path=os.getenv('CHROMIUM_PATH','/usr/bin/chromium'),args=['--no-sandbox']); page=b.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True); errors=[];page.on('pageerror',lambda e:errors.append(str(e)));page.on('dialog',lambda d:d.accept());page.set_content(html.replace('<head>','<head>'+stub,1))
 date=page.evaluate('(()=>{let d=new Date();d.setDate(d.getDate()+1);return dateKey(d)})()')
 page.evaluate('''d=>{state.events=[{id:'e1',title:'팀 회의',date:d,time:'10:00',duration:90},{id:'e2',title:'수업',date:d,time:'11:00',duration:60},{id:'e3',title:'시간 미정',date:d,time:''}];state.tasks=[{id:'t1',title:'딥러닝 과제',date:d,importance:3,minutes:60,done:false},{id:'t2',title:'자료 정리',date:d,importance:2,minutes:30,done:false},{id:'t3',title:'완료한 일',date:d,importance:3,minutes:30,done:true}];save();go('agent')}''',date)
 page.get_by_role('button',name='시간 충돌 점검').click();page.get_by_text('시간 겹침',exact=True).wait_for();assert page.get_by_text('팀 회의',exact=True).is_visible();page.get_by_role('button',name='닫기').click()
 # half-open intervals; unknown duration = 60; cross-day overlap; date only excluded
 assert page.evaluate('d=>overlappingEvents({date:d,time:"12:00",duration:30}).length',date)==0
 assert page.evaluate('d=>overlappingEvents({date:d,time:"10:30"}).length',date)==2
 assert page.evaluate('d=>overlappingEvents({date:d,time:""}).length',date)==0
 assert page.evaluate('''d=>{let x=new Date(d+'T12:00:00');x.setDate(x.getDate()-1);return overlap(eventInterval({date:dateKey(x),time:'23:30',duration:120}),eventInterval({date:d,time:'00:30',duration:60}))}''',date)
 # scheduling UI, no mutation without approval, failed save rollback
 page.get_by_role('button',name='하루 계획 만들기').click();page.locator('#planDate').fill(date);page.locator('#planStart').fill('09:00');page.locator('#planEnd').fill('15:00');page.get_by_role('button',name='계획 미리보기').click();page.get_by_role('heading',name='추천 계획 2개').wait_for();assert page.locator('.planChoice:checked').count()==0;assert page.evaluate('state.events.length')==3
 assert page.evaluate('planDraft.slots.every(x=>!overlappingEvents(x).length)');assert page.evaluate('planDraft.slots.every(x=>x.taskId!=="t3")');assert page.evaluate('planDraft.untimed.length')==1
 page.evaluate("document.getElementById('toast').style.display='none'");page.screenshot(path='/tmp/GENESIS_v1.5_planner.png')
 page.locator('.planChoice').first.check();page.evaluate('GenesisNative.fail=true');page.get_by_role('button',name='선택 일정 추가').click();assert page.evaluate('state.events.length')==3
 page.evaluate('GenesisNative.fail=false');page.get_by_role('button',name='선택 일정 추가').click();assert page.evaluate('state.events.length')==4;assert page.evaluate('state.events.filter(e=>e.sourceTaskId).length')==1
 assert page.evaluate('d=>makeDayPlan(d,540,900,10).slots.length',date)==1
 # backup normalization keeps new fields and source task ID
 assert page.evaluate('normalizeRestoredState(state).events.some(e=>e.sourceTaskId&&e.duration)')
 # batch includes a conflicting event and two overlapping proposals; only one approved, others left pending
 page.evaluate('''d=>{addActions([{type:'event',title:'충돌하는 일정',date:d,time:'10:15',duration:30},{type:'event',title:'새 일정 A',date:d,time:'17:00',duration:60},{type:'event',title:'새 일정 B',date:d,time:'17:30',duration:30},{type:'task',title:'AI 할 일',date:d,importance:3,minutes:45}]);save();go('agent')}''',date)
 assert page.locator('.proposalChoice:checked').count()==0;page.get_by_role('button',name='전체 선택 / 해제').click();assert page.locator('.proposalChoice:checked').count()==4
 page.evaluate('GenesisNative.fail=true');page.get_by_role('button',name='선택 승인').click();assert page.evaluate('pending().length')==4;assert page.evaluate('state.tasks.length')==3
 page.evaluate('GenesisNative.fail=false');page.get_by_role('button',name='전체 선택 / 해제').click();page.get_by_role('button',name='선택 승인').click();assert page.evaluate('pending().length')==2;assert page.evaluate('state.tasks.some(t=>t.title==="AI 할 일"&&t.minutes===45&&t.importance===3)');assert page.evaluate('state.events.filter(e=>e.title.startsWith("새 일정")).length')==1
 page.get_by_role('button',name='전체 선택 / 해제').click();page.get_by_role('button',name='선택 거절').click();assert page.evaluate('pending().length')==0
 assert page.evaluate("JSON.parse(GenesisNative.store['genesis.life.v1']).proposals.filter(x=>x.status==='approved').length") == 2
 assert not errors,errors;b.close();print('PASS: conflicts including midnight and adjacent intervals; local MLP day plan; untimed warning; selective approval; no duplicate task plan; storage rollback; restored metadata; batch conflict revalidation and rejection; no JS errors.')
