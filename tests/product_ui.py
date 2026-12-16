"""v3.5 UI regression using Chromium, simulated native storage only."""
from pathlib import Path
from playwright.sync_api import sync_playwright
import os
root=Path(__file__).resolve().parents[1]
html=(root/'app/src/main/assets/index.html').read_text()
stub='''<script>Object.defineProperty(window,'localStorage',{value:{getItem:k=>null,setItem(){},removeItem(){}}});window.GenesisNative={store:{},hasApiKey(){return false},getSecureValue(k){return this.store[k]??null},setSecureValue(k,v){this.store[k]=v;return true}};</script>'''
with sync_playwright() as p:
 b=p.chromium.launch(executable_path=os.getenv('CHROMIUM_PATH','/usr/bin/chromium'),args=['--no-sandbox']);page=b.new_page(viewport={'width':390,'height':844},is_mobile=True,has_touch=True);errors=[];page.on('pageerror',lambda e:errors.append(str(e)));page.set_content(html.replace('<head>','<head>'+stub,1));page.evaluate('state.onboardingComplete=true;render()')
 assert page.get_by_role('button',name='할 일 추가').bounding_box()['y']<350
 assert page.locator('nav button').count()==6
 page.get_by_role('button',name='할 일 추가').click();page.locator('#fTitle').fill('테스트 과제');page.get_by_role('button',name='저장',exact=True).click();assert page.evaluate('state.tasks.length')==1
 page.get_by_role('button',name='세계 전환').click();page.locator('#sheet').get_by_role('button',name='REAL WORLD').click();assert page.evaluate("page==='life'")
 page.evaluate("state.worlds=[{id:'a',title:'재학',goal:'가상 학업',notes:[],hours:25,budget:100000,parent:null},{id:'b',title:'개발자 준비',goal:'가상 목표',notes:[],hours:40,budget:200000,parent:'a'}];Object.assign(state,normalizeWorldData(state));go('home')")
 page.get_by_role('button',name='세계 전환').click();page.locator('#sheet').get_by_role('button',name='재학',exact=False).click();assert page.locator('#sheetTitle').inner_text()=='재학';page.get_by_role('button',name='닫기').click();assert page.locator('.tree-children .tree-children .world-node').count()==1
 page.screenshot(path='/tmp/genesis40_world.png')
 page.get_by_role('button',name='AI 비서',exact=True).click();m=page.locator('#msg');m.fill('첫 번째 줄');m.press('Shift+Enter');m.type('두 번째 줄');assert m.input_value()=='첫 번째 줄\n두 번째 줄';assert m.bounding_box()['height']>46
 page.get_by_role('button',name='홈',exact=True).click();page.get_by_role('button',name='AI 비서',exact=True).click();assert page.locator('#msg').input_value()=='첫 번째 줄\n두 번째 줄'
 for width,height in [(320,568),(390,844),(430,932),(390,480)]:
  page.set_viewport_size({'width':width,'height':height});assert page.evaluate('document.documentElement.scrollWidth<=innerWidth');assert page.locator('#msg').bounding_box()['y']+page.locator('#msg').bounding_box()['height']<=height
 page.set_viewport_size({'width':390,'height':844});page.evaluate("chatDraft='';go('home');state=blank();state.onboardingComplete=true;render();document.getElementById('toast').style.display='none'");page.screenshot(path='/tmp/genesis40_home.png');page.get_by_role('button',name='AI 비서',exact=True).click();page.screenshot(path='/tmp/genesis40_chat.png');assert not errors,errors
 print('PASS: quick entry, six tabs, real/parallel picker, tree nesting, multiline draft, responsive widths, no JS errors.');b.close()
