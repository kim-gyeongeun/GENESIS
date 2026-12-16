"""Release candidate: mocked native persistence and AI, not device tests."""
from pathlib import Path
from playwright.sync_api import sync_playwright
import os
html=(Path(__file__).resolve().parents[1]/'app/src/main/assets/index.html').read_text()
stub='''<script>Object.defineProperty(window,'localStorage',{value:{getItem:k=>null,setItem(){},removeItem(){}}});window.GenesisNative={store:{},fail:false,hasApiKey(){return true},getSecureValue(k){return this.store[k]??null},setSecureValue(k,v){if(this.fail)return false;this.store[k]=v;return true},startRestore(p,id){return true},request(id,model,method,body){setTimeout(()=>nativeReply(id,200,JSON.stringify({candidates:[{content:{parts:[{text:JSON.stringify({reply:'테스트 답변',actions:[{type:'task',title:'새 제안',minutes:30,importance:2,date:''}]})}]}}]})),30)}};</script>'''
with sync_playwright() as p:
 b=p.chromium.launch(executable_path=os.getenv('CHROMIUM_PATH','/usr/bin/chromium'),args=['--no-sandbox']);page=b.new_page();page.set_default_timeout(5000);errors=[];page.on('pageerror',lambda e:errors.append(str(e)));page.on('dialog',lambda d:d.accept());page.set_content(html.replace('<head>','<head>'+stub,1));
 assert page.evaluate("priority({date:'invalid',importance:2,minutes:30})>=0")
 page.evaluate("state.onboardingComplete=true;go('chat');settings();document.getElementById('model').value='models/gemini-3.8-flash';saveSettings({preventDefault(){}})");assert page.evaluate("state.model==='gemini-3.8-flash'")
 page.evaluate("state.tasks=[{id:'a',title:'현재 기록',importance:2,minutes:30,done:false,date:''}];openRestoreSheet();document.getElementById('restorePass').value='testpassword123';restoreEncryptedBackup({preventDefault(){}});state.tasks.push({id:'b',title:'새 기록',importance:2,minutes:30,done:false,date:''});nativeBackupReply(String(backupSeq),0,JSON.stringify({format:'GENESIS_BACKUP',schemaVersion:1,data:blank()}))");assert page.evaluate('state.tasks.length===2')
 page.evaluate("openRestoreSheet();document.getElementById('restorePass').value='testpassword123';chatBusy=true;restoreEncryptedBackup({preventDefault(){}});chatBusy=false");assert page.evaluate('backupRequests.size===0')
 page.evaluate("closeSheet();state.proposals=[];GenesisNative.fail=true;reviewLife()");page.wait_for_function('!agentBusy');assert page.evaluate('state.proposals.length===0')
 page.evaluate("state.brief='기존 브리핑';state.briefDate='2026-12-01';makeBrief()");page.wait_for_function('!briefBusy');assert page.evaluate("state.brief==='기존 브리핑'&&state.briefDate==='2026-12-01'")
 page.evaluate("GenesisNative.fail=false;go('chat');document.getElementById('msg').value='테스트';let promise=sendChat({preventDefault(){}});GenesisNative.fail=true;promise")
 assert page.evaluate("state.chat.length===1&&state.chat[0].role==='user'&&state.proposals.length===0")
 assert not errors,errors
 print('PASS: invalid priority date, full model ID, stale restore rejection, busy restore guard, proposal/brief/chat rollback.');b.close()
