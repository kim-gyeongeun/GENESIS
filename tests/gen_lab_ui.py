from pathlib import Path
from playwright.sync_api import sync_playwright
import os
root=Path(__file__).resolve().parents[1]
html=(root/'app/src/main/assets/index.html').read_text()
stub='''<script>Object.defineProperty(window,'localStorage',{value:{getItem:k=>null,setItem(){},removeItem(){}}});window.GenesisNative={store:{},fail:false,last:null,delay:30,hasApiKey(){return true},getSecureValue(k){return this.store[k]??null},setSecureValue(k,v){if(this.fail)return false;this.store[k]=v;return true},request(id,model,method,body){this.last=JSON.parse(body);setTimeout(()=>nativeReply(id,200,JSON.stringify({candidates:[{content:{parts:[{text:JSON.stringify({summary:'기록을 연결한 분석 예시',question:'다음에 무엇을 시도할까요?',action:'학습 계획 확인',sourceIds:[1,999]})}]}}]})),this.delay)}};</script>'''
with sync_playwright() as p:
 b=p.chromium.launch(executable_path=os.getenv('CHROMIUM_PATH','/usr/bin/chromium'),args=['--no-sandbox']);page=b.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True);page.set_default_timeout(4000);errors=[];page.on('pageerror',lambda e:errors.append(str(e)));page.on('dialog',lambda d:d.accept());page.set_content(html.replace('<head>','<head>'+stub,1))
 page.evaluate('''state.onboardingComplete=true;state.journal=[{id:'j',kind:'일기',text:'현실 전용 비밀',created:Date.now()}];state.worlds=[{id:'a',title:'재학',goal:'학업',notes:[{id:'n',text:'가상 A 경험',created:Date.now()}],hours:25,budget:150000},{id:'b',title:'휴학',goal:'다른 세계 비밀',notes:[],hours:40,budget:0}];Object.assign(state,normalizeWorldData(state));render()''')
 page.get_by_role('button',name='질문에 답하기').click();page.locator('#curiosityAnswer').fill('현실 답변 비밀');page.get_by_role('button',name='답변 저장',exact=True).click();assert page.evaluate('state.curiosityAnswers.length===1&&GenesisNative.last===null')
 page.evaluate("insightSheet('a')");page.get_by_role('button',name='GEN DREAM',exact=True).click();page.get_by_text('기록을 연결한 분석 예시').wait_for();prompt=page.evaluate('JSON.stringify(GenesisNative.last)');assert '가상 A 경험' in prompt and '현실 전용 비밀' not in prompt and '다른 세계 비밀' not in prompt and '현실 답변 비밀' not in prompt
 assert page.evaluate("state.insights[0].scope==='a'&&state.insights[0].sources.length===1")
 page.locator('textarea[name=answer]').fill('가상 후속 답변');page.get_by_role('button',name='답변 저장',exact=True).last.click();assert page.evaluate("state.curiosityAnswers.some(x=>x.scope==='a'&&x.answer==='가상 후속 답변')")
 page.get_by_role('button',name='현실 할 일로 제안').click();assert page.evaluate('state.tasks.length===0&&state.proposals.length===1')
 for mode in ['CURIOSITY ENGINE','GEN REFLECTION','GEN INSIGHT']:
  page.get_by_role('button',name=mode,exact=True).click();page.wait_for_function('!worldBusy')
 assert page.evaluate('state.insights.length===4');assert page.evaluate("normalizeRestoredState(JSON.parse(JSON.stringify(state))).insights.length===4")
 page.evaluate("insightSheet(null)");assert page.get_by_text('기록을 연결한 분석 예시').count()==0
 page.get_by_role('button',name='GEN REFLECTION',exact=True).click();page.wait_for_function('!worldBusy');prompt=page.evaluate('JSON.stringify(GenesisNative.last)');assert '현실 전용 비밀' in prompt and '가상 A 경험' not in prompt
 page.evaluate("GenesisNative.fail=true;insightSheet('a')");page.get_by_role('button',name='GEN DREAM',exact=True).click();page.wait_for_function('!worldBusy');assert page.evaluate('state.insights.length===5');page.evaluate('GenesisNative.fail=false')
 page.evaluate("insightSheet('a')");page.evaluate("document.getElementById('toast').style.display='none';document.getElementById('sheet').scrollTop=0;document.getElementById('overlay').scrollTop=0");page.screenshot(path=os.getenv('GENESIS_LAB_SCREEN','/tmp/genesis33_lab.png'));page.evaluate("deleteWorld('a')");assert page.evaluate("state.insights.every(x=>x.scope!=='a')&&state.curiosityAnswers.every(x=>x.scope!=='a')");assert not errors,errors
 print('PASS: local question without network, all four AI modes (mock), scope privacy, references, answers, proposal approval boundary, restore, rollback, deletion, no JS errors.');b.close()
