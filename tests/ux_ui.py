"""v1.6 Chromium UX regression; native storage is simulated."""
from pathlib import Path
from playwright.sync_api import sync_playwright
import os
ROOT=Path(__file__).resolve().parents[1]
html=(ROOT/'app/src/main/assets/index.html').read_text()
stub='''<script>Object.defineProperty(window,'localStorage',{value:{getItem:k=>null,setItem(){},removeItem(){}}});window.GenesisNative={store:{},hasApiKey(){return false},getSecureValue(k){return this.store[k]??null},setSecureValue(k,v){if(this.fail)return false;this.store[k]=v;return true}};</script>'''
with sync_playwright() as p:
    b=p.chromium.launch(executable_path=os.getenv('CHROMIUM_PATH','/usr/bin/chromium'),args=['--no-sandbox'])
    page=b.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True)
    errors=[];page.on('pageerror',lambda e:errors.append(str(e)))
    page.set_content(html.replace('<head>','<head>'+stub,1))
    page.get_by_role('heading',name='GENESIS 시작하기').wait_for()
    page.get_by_role('button',name='기록부터 시작').click()
    assert page.evaluate('state.onboardingComplete')
    assert page.get_by_role('heading',name='GENESIS 시작하기').count()==0
    page.get_by_role('button',name='할 일 추가').click();page.locator('#fTitle').fill('프로젝트 정리');page.get_by_role('button',name='저장',exact=True).click()
    page.get_by_role('button',name='삭제',exact=True).click();assert page.evaluate('state.tasks.length')==0
    page.get_by_role('button',name='실행 취소').click();assert page.evaluate('state.tasks[0].title')=='프로젝트 정리'
    page.evaluate('GenesisNative.fail=true');page.get_by_role('button',name='삭제',exact=True).click();assert page.evaluate('state.tasks.length')==1
    page.evaluate('GenesisNative.fail=false');page.get_by_role('button',name='삭제',exact=True).click()
    page.evaluate('GenesisNative.fail=true');page.get_by_role('button',name='실행 취소').click();assert page.evaluate('state.tasks.length')==0
    page.evaluate('GenesisNative.fail=false');page.get_by_role('button',name='실행 취소').click();assert page.evaluate('state.tasks.length')==1
    page.get_by_role('button',name='AI 비서',exact=True).click();page.locator('#msg').fill('작성 중인 메시지')
    page.get_by_role('button',name='홈',exact=True).click();page.get_by_role('button',name='AI 비서',exact=True).click();assert page.locator('#msg').input_value()=='작성 중인 메시지'
    page.evaluate("state.chat=Array.from({length:20},(_,i)=>({role:i%2?'assistant':'user',text:'긴 메시지 '+i+' '+('문장 '.repeat(100))}));render()")
    assert page.locator('#chatHistory').evaluate('(x)=>x.scrollHeight>x.clientHeight')
    for width,height in [(320,568),(390,844),(430,932),(390,480)]:
        page.set_viewport_size({'width':width,'height':height})
        assert page.locator('#msg').is_in_viewport() if hasattr(page.locator('#msg'),'is_in_viewport') else page.locator('#msg').bounding_box()['y']+page.locator('#msg').bounding_box()['height']<=height
        assert page.evaluate('document.documentElement.scrollWidth<=innerWidth')
    page.get_by_role('button',name='설정',exact=True).click();assert page.get_by_role('dialog').is_visible();assert page.get_by_role('button',name='예시 데이터 추가').count()==0
    page.keyboard.press('Escape');assert not page.get_by_role('dialog').is_visible()
    assert not errors,errors
    print('PASS: onboarding, undo, delete/undo rollback, chat draft, independent scroll, 320/390/430px layouts and reduced-height viewport, settings without seed, Escape; no JS errors.')
    # Screenshots use empty state; no fabricated records.
    page.set_viewport_size({'width':390,'height':844})
    page.evaluate("state=blank();state.onboardingComplete=true;chatDraft='';dismissUndo();document.getElementById('toast').style.display='none';go('home')")
    out=Path(os.getenv('GENESIS_SCREENSHOT_DIR','/tmp'));out.mkdir(parents=True,exist_ok=True)
    page.screenshot(path=str(out/'GENESIS_v1.6_home.png'))
    page.get_by_role('button',name='AI 비서',exact=True).click();page.screenshot(path=str(out/'GENESIS_v1.6_chat.png'))
    b.close()
