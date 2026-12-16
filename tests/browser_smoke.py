"""Local Chromium smoke test. Gemini responses mocked, no live API key needed."""
from pathlib import Path
from playwright.sync_api import sync_playwright
import json, os
ROOT=Path(__file__).resolve().parents[1]
with sync_playwright() as p:
    browser=p.chromium.launch(executable_path=os.getenv('CHROMIUM_PATH','/usr/bin/chromium'),args=['--no-sandbox'])
    page=browser.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True)
    errors=[]; page.on('pageerror',lambda e:errors.append(str(e)));page.on('dialog',lambda d:d.accept())
    html=(ROOT/'app/src/main/assets/index.html').read_text(encoding='utf-8')
    # Test using in-memory storage because the sandbox blocks navigation.
    def load(page, stored=None):
        stub="<script>window.testStore="+json.dumps(stored or {})+";Object.defineProperty(window,'localStorage',{value:{getItem:k=>window.testStore[k]??null,setItem:(k,v)=>window.testStore[k]=v}});</script>"
        page.set_content(html.replace('<head>','<head>'+stub,1))
    load(page)
    page.get_by_role('heading',name='오늘의 GENESIS').wait_for()
    page.get_by_role('button',name='할 일 추가').click();page.locator('#fTitle').fill('시험 공부');page.locator('#fDate').fill('2027-01-01');page.locator('#fImportance').select_option('3');page.locator('#fMinutes').fill('60');page.get_by_role('button',name='저장',exact=True).click()
    assert page.get_by_text('시험 공부',exact=True).is_visible()
    page.get_by_role('button',name='라이프',exact=True).click();page.get_by_role('button',name='완료 전환').click();assert page.locator('.doneText').count()==1
    page.get_by_role('button',name='완료 전환').click()
    page.get_by_role('button',name='일정',exact=True).click();page.get_by_role('button',name='추가',exact=True).click();page.locator('#fTitle').fill('회의');page.locator('#fTime').fill('15:00');page.get_by_role('button',name='저장',exact=True).click();assert page.get_by_text('회의',exact=True).is_visible()
    page.get_by_role('button',name='지출',exact=True).click();page.get_by_role('button',name='추가',exact=True).click();page.locator('#fTitle').fill('커피');page.locator('#fAmount').fill('4500');page.get_by_role('button',name='저장',exact=True).click();assert page.locator('.number').inner_text()=='4,500원'
    page.get_by_role('button',name='메모리',exact=True).click();page.get_by_role('button',name='추가',exact=True).click();page.locator('#fText').fill('Java 개발을 배우고 싶다.');page.locator('#fCat').select_option('목표');page.get_by_role('button',name='저장',exact=True).click();page.locator('#mq').fill('Java');page.get_by_role('button',name='키워드 검색').click();assert page.get_by_text('Java 개발을 배우고 싶다.',exact=True).is_visible()
    stored=page.evaluate('window.testStore');page.close();page=browser.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True);page.on('pageerror',lambda e:errors.append(str(e)));page.on('dialog',lambda d:d.accept());load(page,stored);page.get_by_text('시험 공부',exact=True).wait_for();assert page.get_by_text('회의',exact=True).is_visible()
    # Verify native bridge protocol and mock AI outputs; not a real Gemini call.
    page.evaluate('''() => { window.GenesisNative={savedKey:'',secureStore:{},hasApiKey(){return !!this.savedKey},setApiKey(k){this.savedKey=k;return true},clearApiKey(){this.savedKey='';return true},getSecureValue(k){return this.secureStore[k]??null},setSecureValue(k,v){this.secureStore[k]=v;return true},removeSecureValue(k){delete this.secureStore[k];return true},startBackup(pass,stateJson,id){this.lastBackupPass=pass;this.lastBackupState=stateJson;setTimeout(()=>window.nativeBackupReply(id,0,'암호화 백업 파일을 저장했어요.'),10);return true},startRestore(pass,id){this.lastRestorePass=pass;let data={tasks:[{id:'restored-task',title:'복원된 백업 할 일',date:'2027-01-03',done:false,importance:3,minutes:40}],events:[],expenses:[],memories:[],proposals:[],chat:[],scans:[],model:'gemini-3.8-flash',embedModel:'gemini-embedding-001'};let envelope={format:'GENESIS_BACKUP',schemaVersion:1,data};setTimeout(()=>window.nativeBackupReply(id,1,JSON.stringify(envelope)),10);return true},request(id,model,method,body){this.lastRequestArgCount=arguments.length;let obj=JSON.parse(body);let prompt=obj.contents?.[0]?.parts?.[0]?.text||'';let actions=[{type:'task',title:'AI 제안 할 일',date:'2027-01-02',reason:'테스트'}];if(prompt.includes('기억 제안 정책:'))actions.push({type:'memory',text:'Java 백엔드 개발을 장기 목표로 하고 있다.',category:'목표',reason:'장기 목표로 반복해 언급했어요.'});let output=method==='embedContent'?{embedding:{values:[1,0,0]}}:{candidates:[{content:{parts:[{text:obj.generationConfig.responseMimeType==='application/json'?JSON.stringify({reply:'테스트 응답',actions}):'테스트 브리핑'}]}}]};setTimeout(()=>window.nativeReply(Number(id),200,JSON.stringify(output)),10)}}}''')
    page.get_by_role('button',name='설정',exact=True).click();page.locator('#apiKey').fill('TEST_MOCK_ONLY');page.locator('#memorySuggestions').check();page.get_by_role('button',name='설정 저장').click()
    page.get_by_role('button',name='AI 브리핑 생성').click();page.get_by_text('테스트 브리핑',exact=True).wait_for()
    page.get_by_role('button',name='AI 비서',exact=True).click()
    page.get_by_role('button',name='AI 비서',exact=True).click();page.locator('#msg').fill('할 일 추가해 줘');page.get_by_role('button',name='전송').click();page.get_by_text('테스트 응답',exact=False).wait_for();page.get_by_role('button',name='에이전트',exact=True).click();assert page.get_by_text('Java 백엔드 개발을 장기 목표로 하고 있다.',exact=True).is_visible();page.get_by_role('button',name='승인 및 추가').first.click();page.get_by_text('반영 완료',exact=True).wait_for();page.get_by_role('button',name='승인 및 추가').first.click();page.get_by_role('button',name='라이프',exact=True).click();page.get_by_role('button',name='할 일',exact=True).click();assert page.get_by_text('AI 제안 할 일',exact=True).is_visible();assert page.evaluate('window.GenesisNative.lastRequestArgCount')==4;assert page.evaluate("addActions([{type:'task',title:'AI 제안 할 일',date:'2027-01-02',reason:'중복 테스트'}])") == 0;page.get_by_role('button',name='메모리',exact=True).click();assert page.get_by_text('Java 백엔드 개발을 장기 목표로 하고 있다.',exact=True).is_visible();page.get_by_role('button',name='AI 의미 검색 인덱스 만들기').click();page.get_by_text('의미 검색 인덱스 2/2개').wait_for();page.locator('#mq').fill('개발');page.get_by_role('button',name='AI 의미 검색',exact=True).click();page.get_by_role('heading',name='AI 유사 기억').wait_for()
    # Test local image loading with tiny PNG (generated by canvas in Chromium).
    import base64
    data=page.evaluate("""() => {let c=document.createElement('canvas');c.width=200;c.height=100;let x=c.getContext('2d');x.fillStyle='white';x.fillRect(0,0,200,100);x.fillStyle='black';x.fillText('TEST NOTICE',10,20);return c.toDataURL('image/png').split(',')[1]}""")
    page.get_by_role('button',name='홈',exact=True).click();page.get_by_role('button',name='스마트 스캔',exact=True).click();page.locator('#file').set_input_files({'name':'test.png','mimeType':'image/png','buffer':base64.b64decode(data)});page.get_by_role('img',name='선택한 사진').wait_for();page.get_by_role('button',name='AI로 분석하기').click();page.get_by_role('heading',name='분석 결과').wait_for();page.get_by_role('button',name='기억으로 저장').click()
    # Verify encrypted-backup UI flow and restore validation using a native bridge stub.
    page.get_by_role('button',name='설정',exact=True).click();page.get_by_role('button',name='암호화 백업').click();page.locator('#backupPass').fill('a-strong-test-passphrase');page.locator('#backupPass2').fill('a-strong-test-passphrase');page.get_by_role('button',name='백업 파일 만들기').click();page.get_by_text('암호화 백업 파일을 저장했어요.',exact=True).wait_for();assert page.evaluate('window.GenesisNative.lastBackupState.length>0')
    page.get_by_role('button',name='설정',exact=True).click();page.get_by_role('button',name='백업 복원').click();page.locator('#restorePass').fill('a-strong-test-passphrase');page.get_by_role('button',name='백업 파일 선택').click();page.get_by_text('복원된 백업 할 일',exact=True).wait_for();assert page.evaluate("window.GenesisNative.secureStore['genesis.life.v1'].includes('복원된 백업 할 일')")
    page.get_by_role('button',name='홈',exact=True).click();page.evaluate("document.getElementById('toast').style.display='none'");page.screenshot(path='/tmp/genesis_home.png')
    assert not errors,errors
    print('PASS: 6 screens, local CRUD, storage reload, MLP, mocked Gemini chat/briefing/embeddings/scan, memory proposals, approval, duplicate guard, encrypted backup callback, restore validation and persistence. No JS errors.')
    # A separate Android-like session migrates the v1.1 plaintext localStorage record into the native encrypted store.
    migration_page=browser.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True)
    migration_page.on('pageerror',lambda e:errors.append(str(e)))
    legacy={'genesis.life.v1':json.dumps({'tasks':[{'id':'old1','title':'이전 버전에서 가져온 할 일','date':'2027-01-05','done':False,'importance':2,'minutes':30}],'events':[],'expenses':[],'memories':[],'proposals':[],'chat':[],'scans':[]})}
    migration_stub="<script>window.legacyTestStore="+json.dumps(legacy)+";window.secureTestStore={};Object.defineProperty(window,'localStorage',{value:{getItem:k=>window.legacyTestStore[k]??null,setItem:(k,v)=>window.legacyTestStore[k]=v,removeItem:k=>delete window.legacyTestStore[k]}});window.GenesisNative={hasApiKey(){return false},getSecureValue(k){return window.secureTestStore[k]??null},setSecureValue(k,v){window.secureTestStore[k]=v;return true},startBackup(){return true},startRestore(){return true}};</script>"
    migration_page.set_content(html.replace('<head>','<head>'+migration_stub,1))
    migration_page.get_by_text('이전 버전에서 가져온 할 일',exact=True).wait_for()
    assert migration_page.evaluate("!!window.secureTestStore['genesis.life.v1'] && !('genesis.life.v1' in window.legacyTestStore)")
    migration_page.get_by_role('button',name='설정',exact=True).click();migration_page.get_by_text('기존 기록을 암호화 저장소로 안전하게 이전했어요.',exact=True).wait_for()
    assert not errors,errors
    migration_page.close()
    browser.close()
