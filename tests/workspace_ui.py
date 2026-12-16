from pathlib import Path
from playwright.sync_api import sync_playwright
import os
root=Path(__file__).resolve().parents[1]
html=(root/'app/src/main/assets/index.html').read_text()
stub='''<script>Object.defineProperty(window,'localStorage',{value:{getItem:k=>null,setItem(){},removeItem(){}}});window.GenesisNative={store:{},fail:false,last:null,hasApiKey(){return true},getSecureValue(k){return this.store[k]??null},setSecureValue(k,v){if(this.fail)return false;this.store[k]=v;return true},request(id,model,method,body){this.last=JSON.parse(body);setTimeout(()=>nativeReply(id,200,JSON.stringify({candidates:[{content:{parts:[{text:'가상 세계의 조건에 맞춰 계획을 세워볼까요?'}]}}]})),50)}};</script>'''
with sync_playwright() as p:
 b=p.chromium.launch(executable_path=os.getenv('CHROMIUM_PATH','/usr/bin/chromium'),args=['--no-sandbox']);page=b.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True);errors=[];page.set_default_timeout(6000);page.on('pageerror',lambda e:errors.append(str(e)));page.on('dialog',lambda d:d.accept());page.set_content(html.replace('<head>','<head>'+stub,1))
 page.evaluate("state.worlds=[{id:'a',title:'재학',goal:'가상 학업',notes:[],hours:25,budget:100000,parent:null},{id:'b',title:'휴학',goal:'다른 세계 비밀',notes:[],hours:40,budget:200000,parent:null}];state.tasks=[{id:'real',title:'현실 비밀',done:false,date:'',importance:2,minutes:30}];Object.assign(state,normalizeWorldData(state));go('world');openWorld('a')")
 page.get_by_role('button',name='생활 기록',exact=True).click()
 for typ,title in [('tasks','가상 과제'),('events','가상 수업'),('expenses','가상 교재'),('goals','가상 목표')]:
  page.evaluate(f"worldRecords('a','{typ}')");page.get_by_role('button',name='추가',exact=True).click();page.locator('#wrTitle').fill(title);page.locator('#wrDate').fill('2027-01-04')
  if typ=='events':page.locator('#wrTime').fill('09:30')
  if typ=='expenses':page.locator('#wrAmount').fill('5000')
  page.get_by_role('button',name='저장',exact=True).click();page.get_by_text(title,exact=True).wait_for()
  assert page.evaluate(f"getWorld('a').records.{typ}.length") == 1
 page.evaluate("worldRecords('a','tasks')");page.get_by_role('button',name='완료',exact=True).click();assert page.evaluate("getWorld('a').records.tasks[0].done")
 page.get_by_role('button',name='수정',exact=True).click();page.locator('#wrTitle').fill('가상 과제 수정');page.get_by_role('button',name='저장',exact=True).click();page.get_by_text('가상 과제 수정',exact=True).wait_for()
 page.evaluate("worldRecords('a','expenses')");page.get_by_role('button',name='삭제',exact=True).click();assert page.evaluate("getWorld('a').records.expenses.length") == 0
 assert page.evaluate("Object.values(getWorld('b').records).every(x=>x.length===0)&&state.tasks.length===1&&state.events.length===0&&state.expenses.length===0")
 page.evaluate("worldChat('a')");page.locator('#worldMsg').fill('어떤 계획이 좋을까?');page.get_by_role('button',name='보내기',exact=True).click();page.get_by_text('가상 세계의 조건에 맞춰 계획을 세워볼까요?',exact=True).wait_for();assert page.evaluate("getWorld('a').conversation.length===2&&getWorld('b').conversation.length===0&&state.chat.length===0&&state.proposals.length===0")
 prompt=page.evaluate('JSON.stringify(GenesisNative.last)');assert '가상 과제 수정' in prompt and '현실 비밀' not in prompt and '다른 세계 비밀' not in prompt
 page.screenshot(path=os.getenv('GENESIS_CHAT_SCREEN','/tmp/genesis31_chat.png'))
 assert page.evaluate("normalizeRestoredState(JSON.parse(JSON.stringify(state))).worlds[0].conversation.length===2&&normalizeRestoredState(JSON.parse(JSON.stringify(state))).worlds[0].records.tasks[0].done")
 page.evaluate("worldRecords('a','tasks')");page.screenshot(path=os.getenv('GENESIS_RECORD_SCREEN','/tmp/genesis31_records.png'))
 page.evaluate('GenesisNative.fail=true');page.get_by_role('button',name='추가',exact=True).click();page.locator('#wrTitle').fill('실패할 기록');page.get_by_role('button',name='저장',exact=True).click();assert page.evaluate("getWorld('a').records.tasks.length===1")
 page.evaluate('GenesisNative.fail=false');page.evaluate("worldChat('a')");page.get_by_role('button',name='대화 삭제',exact=True).click();assert page.evaluate("getWorld('a').conversation.length===0")
 assert not errors,errors
 print('PASS: 4 record types, CRUD, completion, world/real isolation, mocked GEN, prompt isolation, backup normalization, rollback, chat deletion.');b.close()
