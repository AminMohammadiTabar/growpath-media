"""Offline Mustache fixture/browser tests; not a running Spring server."""
import re, html, os, mimetypes, unittest, base64
from bs4 import BeautifulSoup
from pathlib import Path
from urllib.parse import urlsplit
from playwright.sync_api import sync_playwright, expect
# Shared regression suite lives in the workspace; render from the independent web module.
root=Path(__file__).resolve().parents[1]/'GrowPathService'
t=root/'src/main/resources/templates'
static=root/'src/main/resources/static'

def render(name,model):
 def get(stack,key):
  for item in reversed(stack):
   if isinstance(item,dict) and key in item: return item[key]
  return None
 def parse(text,stack):
  tokens=re.split(r'(\{\{[^{}]+\}\})',text); pos=0
  def walk(stack,end=None):
   nonlocal pos
   result=[]
   while pos<len(tokens):
    token=tokens[pos];pos+=1
    if not token.startswith('{{'):result.append(token);continue
    key=token[2:-2].strip(); op=key[:1]
    if op=='!': continue
    if op=='/':
     assert key[1:]==end,(key,end);return ''.join(result)
    if op in ('#','^'):
     section=key[1:]; start=pos; value=get(stack,section)
     # consume once to locate section boundary, then repeat as needed
     walk(stack,section); finish=pos
     values=([value] if isinstance(value,dict) else value if isinstance(value,list) else [None] if value else []) if op=='#' else ([] if value else [None])
     for v in values:
      pos=start;result.append(walk(stack+([v] if isinstance(v,dict) else []),section))
     pos=finish
    elif op=='>':result.append(parse((t/(key[1:]+'.mustache')).read_text(),stack))
    else:result.append(html.escape(str(get(stack,key) or (0 if get(stack,key)==0 else '')),quote=True))
   assert end is None,end; return ''.join(result)
  return walk(stack)
 return parse((t/(name+'.mustache')).read_text(),[model])

# Generate sample view models; Java unit/HTTP integration tests cover the actual controllers.
public={'/':'home','/services':'services','/articles':'articles','/media':'media','/contact':'contact'}
# Read the fixed service catalogue from its Java enum so offline fixtures track labels and anchors.
service_source=(root/'src/main/java/com/growthpath/domain/type/ConsultationType.java').read_text()
service_types=[]
for m in re.finditer(r'^\s*[A-Z_]+\("([^"]+)", "([^"]+)", "([^"]+)", "([^"]+)", "([^"]+)", "([^"]+)"\)',service_source,re.M):
    anchor,label,color,icon,summary,description=m.groups()
    service_types.append(dict(anchor=anchor,label=label,color=color,icon=icon,summary=summary,description=description,contactUrl='/contact?subject='+label.replace(' ','%20')+'#contact-form'))
assert len(service_types)==6
pages={path:render('pages/'+name,dict(pageTitle=name,metaDescription='Test',serviceTypes=service_types,**{f'is{k.title()}':k==name for k in public.values()})) for path,name in public.items()}
article_fixture = dict(pageTitle='articles', metaDescription='Test', isArticles=True, query='',
                       articleTotal=1, allCategories=True, allCategoriesUrl='/articles#articles-list',
                       clearSearchUrl='/articles#articles-list',
                       articleCategories=[dict(label='یادگیری', url='/articles?category=2#articles-list')],
                       articles=[dict(id=1, title='عنوان نمونه', category='یادگیری', summary='خلاصه', body='متن نمونه')])
pages['/articles']=render('pages/articles', article_fixture)
media_cards = [
    dict(id=1, title='عادت‌های مطالعه', category='یادگیری', summary='نمونه اول', duration='04:10', hasCover=True),
    dict(id=2, title='تمرکز هنگام مطالعه', category='یادگیری', summary='نمونه دوم'),
    dict(id=3, title='گفت‌وگوی خانوادگی', category='خانواده', summary='نمونه سوم'),
]
media_categories = [dict(label='یادگیری', url='/media?category=2#video-gallery'),
                    dict(label='خانواده', url='/media?category=3#video-gallery')]
media_fixture = dict(pageTitle='media', metaDescription='Test', isMedia=True,
                     allVideoCategories=True, videoCategories=media_categories, videos=media_cards)
pages['/media'] = render('pages/media', media_fixture)
filtered_media = render('pages/media', dict(media_fixture, allVideoCategories=False,
                        videoCategories=[dict(media_categories[0], active=True), media_categories[1]],
                        videos=media_cards[:2]))
source=(root/'src/main/java/com/growthpath/controller/admin/AdminDashboardController.java').read_text()
model=dict(pageTitle='داشبورد',heading='داشبورد مدیریتی',adminName='مدیر سایت',dashboardActive=True,commentTotal='۱۳۶')
for key,method,fields in [('metrics','metric',['label','value','icon','color','detail']),('activities','activity',['title','detail','time','icon','color']),('messages','recent',['name','subject','time','status','state']),('comments','recent',['name','subject','time','status','state'])]:
    block=re.search(r'model.addAttribute\("'+key+r'", List.of\((.*?)\)\);',source,re.S).group(1)
    model[key]=[dict(zip(fields,re.findall(r'"([^"\n]*)"',m))) for m in re.findall(method+r'\((.*?)\)',block)]
block=re.search(r'model.addAttribute\("commentStatuses", List.of\((.*?)\)\);',source,re.S).group(1)
model['commentStatuses']=[dict(zip(vals[::2],vals[1::2])) for vals in [re.findall(r'"([^"\n]*)"',m) for m in re.findall(r'Map.of\((.*?)\)',block)]]
for metric in model['metrics']:
    metric['contactMetric'] = metric['icon'] == 'mail'
    metric['userMetric'] = metric['icon'] == 'users'
pages['/admin/dashboard']=render('admin/dashboard',model)
source=(root/'src/main/java/com/growthpath/controller/admin/AdminArticlesController.java').read_text()
rows=[]
for m in re.finditer(r'seed\((\d+),"([^"]+)","([^"]+)","([^"]+)","([^"]+)","([^"]*)",(\d+),(\d+),(\d+)\)',source):
    i,title,typ,cat,state,date,views,likes,comments=m.groups()
    rows.append(dict(id=int(i),title=title,type=typ,typeLabel={'ARTICLE':'مقاله','NEWS':'خبر'}[typ],category=cat,status=state,statusLabel={'PUBLISHED':'منتشر شده','DRAFT':'پیش‌نویس','ARCHIVED':'بایگانی شده'}[state],date=date or '—',views=views,likes=likes,comments=comments,summary='خلاصه نمونه',body='# '+title+'\n\nمتن نمونه',coverName='',seoTitle='',seoDescription=''))
assert len(rows)==12
cats=list(dict.fromkeys(r['category'] for r in rows))
base=dict(articlesActive=True,articlesPage=True,adminName='مدیر سایت')
def make(path,template,heading,**kw):
    pages[path]=render(template,dict(base,heading=heading,pageTitle=heading,**kw))
make('/admin/articles','admin/articles/list','مدیریت اخبار و مقالات',articleRows=rows,categories=[dict(value=x,label=x) for x in cats])
blank=dict(id=0,title='',summary='',body='',coverName='',seoTitle='',seoDescription='',status='DRAFT',statusLabel='پیش‌نویس',type='ARTICLE',category='')
for item in [blank,*rows]:
    path='/admin/articles/create' if item['id']==0 else f"/admin/articles/{item['id']}/edit"
    make(path,'admin/articles/editor','ایجاد یا ویرایش محتوا',item=item,types=[dict(value=x,label=y,selected=x==item['type']) for x,y in [('ARTICLE','مقاله'),('NEWS','خبر')]],categories=[dict(value=x,label=x,selected=x==item['category']) for x in cats])
    if item['id']:
        make(f"/admin/articles/{item['id']}/preview",'admin/articles/preview','پیش‌نمایش محتوا',item=item)

# Video fixtures are derived from the new controller's explicit seed and library records.
video_source=(root/'src/main/java/com/growthpath/controller/admin/AdminVideosController.java').read_text()
video_library=[]
catalog_source=(root/'src/main/java/com/growthpath/controller/admin/DemoMediaCatalog.java').read_text()
for m in re.finditer(r'new Asset\("([^"]+)", "([^"]+)", "([^"]+)", "([^"]+)", (true|false), (\d+), (\d+)L\)',catalog_source):
    key,name,url,thumb,is_video,seconds,byte_count=m.groups()
    video_library.append(dict(key=key,name=name,url=url,thumb=thumb,kind='video' if is_video=='true' else 'image',seconds=int(seconds),bytes=int(byte_count),kindLabel='ویدئوی آزمایشی' if is_video=='true' else 'تصویر'))
assert len(video_library)==6
assets={a['key']:a for a in video_library}
video_rows=[]
for m in re.finditer(r'seed\((\d+),"([^"]+)","([^"]+)","([^"]+)","([^"]*)",(\d+),(\d+),(\d+),"([^"]+)"\)',video_source):
    i,title,cat,state,date,views,likes,comments,key=m.groups()
    v,c=assets[key+'-video'],assets[key+'-cover']
    video_rows.append(dict(id=int(i),title=title,category=cat,status=state,statusLabel={'PUBLISHED':'منتشر شده','DRAFT':'پیش‌نویس','ARCHIVED':'بایگانی شده'}[state],date=date or '—',views=views,likes=likes,comments=comments,summary='خلاصه نمونه',body='متن نمونه',videoKey=v['key'],videoName=v['name'],videoUrl=v['url'],coverKey=c['key'],coverName=c['name'],coverUrl=c['url'],duration=3,durationLabel='00:03'))
assert len(video_rows)==8
video_cats=list(dict.fromkeys(r['category'] for r in video_rows))
video_base=dict(videosActive=True,videosPage=True,adminName='مدیر سایت')
def make_video(path,template,heading,**kw):
    pages[path]=render('admin/videos/'+template,dict(video_base,heading=heading,pageTitle=heading,**kw))
make_video('/admin/videos','list','مدیریت بلاگ چندرسانه‌ای',videoRows=video_rows,categories=[dict(value=x,label=x) for x in video_cats])
video_blank=dict(id=0,title='',category='',summary='',body='',videoKey='',videoName='',videoUrl='',coverKey='',coverName='',coverUrl='',duration=0,durationLabel='—',status='DRAFT',statusLabel='پیش‌نویس')
for item in [video_blank,*video_rows]:
    path='/admin/videos/create' if item['id']==0 else f"/admin/videos/{item['id']}/edit"
    make_video(path,'editor','ایجاد یا ویرایش ویدئو',item=item,library=video_library,categories=[dict(value=x,label=x,selected=x==item['category']) for x in video_cats])
    if item['id']:make_video(f"/admin/videos/{item['id']}/preview",'preview','پیش‌نمایش ویدئو',item=item)
# An uploaded filename alone must never be treated as a playable URL.
make_video('/admin/videos/9/preview','preview','پیش‌نمایش ویدئو',item=dict(video_rows[0],id=9,videoUrl='',videoName='local.mp4'))

pages['/admin/media']=render('admin/media/list',dict(mediaActive=True,mediaPage=True,adminName='مدیر سایت',heading='کتابخانه رسانه',pageTitle='کتابخانه رسانه',library=video_library))

pages['/admin/comments']=render('admin/comments/list',dict(commentsActive=True,commentsPage=True,adminName='مدیر سایت',heading='مدیریت دیدگاه‌ها',pageTitle='دیدگاه‌ها'))

pages['/admin/contacts']=render('admin/contacts/list',dict(contactsActive=True,contactsPage=True,adminName='مدیر سایت',heading='مدیریت ارتباط با مراجعین',pageTitle='ارتباط با مراجعین'))

pages['/admin/users']=render('admin/users/list',dict(usersActive=True,usersPage=True,adminName='مدیر سایت',heading='مدیریت کاربران',pageTitle='کاربران'))
pages['/admin/settings']=render('admin/settings/list',dict(settingsActive=True,settingsPage=True,adminName='مدیر سایت',heading='تنظیمات وب‌سایت',pageTitle='تنظیمات وب‌سایت | مسیر رشد'))

def data_uri(asset):
    """Inline local assets for a network-isolated test browser."""
    mime = mimetypes.guess_type(asset.name)[0] or 'application/octet-stream'
    return 'data:' + mime + ';base64,' + base64.b64encode(asset.read_bytes()).decode('ascii')

class BrowserRegressionTest(unittest.TestCase):
    """Each test owns a fresh browser session and checks for JS exceptions."""
    @classmethod
    def setUpClass(cls):
        cls.base='http://growth-path.test'
        cls.pw=sync_playwright().start()
        executable=os.environ.get('CHROMIUM_PATH')
        cls.browser=cls.pw.chromium.launch(**({'executable_path':executable} if executable else {}),args=['--no-sandbox'])
    @classmethod
    def tearDownClass(cls):
        cls.browser.close();cls.pw.stop()
    def setUp(self):
        self.context=self.browser.new_context(viewport={'width':1440,'height':1000})
        self.page=self.context.new_page();self.errors=[];self.storage={};self.viewport={'width':1440,'height':1000}
        self.page.on('pageerror',lambda error:self.errors.append(str(error)))
        self.page.set_default_timeout(4000)
    def tearDown(self):
        self.context.close();self.assertEqual([],self.errors,'Unexpected JS errors')
    def go(self,path):
        """Load a real template fixture; mock only navigation and tab-local storage."""
        self.viewport=self.page.viewport_size or self.viewport
        if hasattr(self,'current_path'):
            self.storage=self.page.evaluate('window.__storage || {}')
        self.page.close()
        self.page=self.context.new_page()
        self.page.set_viewport_size(self.viewport)
        self.page.on('pageerror',lambda error:self.errors.append(str(error)))
        self.page.set_default_timeout(4000)
        url=urlsplit(path);self.current_path=url.path
        document = filtered_media if url.path == '/media' and url.query == 'category=2' else pages[url.path]
        soup=BeautifulSoup(document,'html.parser')
        # Keep original markup for link/asset assertions; inline only for this fixture.
        scripts=[tag['src'] for tag in soup.find_all('script',src=True)]
        for tag in soup.find_all('script'):tag.decompose()
        for tag in soup.find_all('link'):
            if tag.get('rel')==['stylesheet']:
                css=(static/tag['href'].lstrip('/')).read_text()
                css=re.sub(r'url\([\'\"]?([^\)\'\"]+)[\'\"]?\)',lambda m:'url("'+data_uri((static/'css'/m[1]).resolve() if not m[1].startswith('/') else static/m[1].lstrip('/'))+'")' if (m[1].startswith('/') or m[1].startswith('../')) and ((static/'css'/m[1]).resolve() if not m[1].startswith('/') else static/m[1].lstrip('/')).is_file() else m[0],css)
                style=soup.new_tag('style');style.string=css;tag.replace_with(style)
            else:tag.decompose()
        for tag in soup.select('img[src],video[src],video[poster],[data-url]'):
            for attr in ('src','poster','data-url'):
                if tag.get(attr,'').startswith('/'):
                    asset=static/tag[attr].lstrip('/')
                    if asset.is_file():tag[attr]=data_uri(asset)
        # about:blank supports history query parameters but not native sessionStorage.
        self.page.set_content(str(soup));self.page.evaluate('(query)=>history.replaceState(null,"","about:blank"+query)',('?'+url.query if url.query else '')+('#'+url.fragment if url.fragment else ''))
        self.page.evaluate('(saved)=>{window.__storage=saved;Object.defineProperty(window,"sessionStorage",{configurable:true,value:{getItem:k=>window.__storage[k]??null,setItem:(k,v)=>window.__storage[k]=String(v)}})}',self.storage)
        self.page.evaluate('document.fonts.ready')
        for script in scripts:self.page.add_script_tag(content=(static/script.lstrip('/')).read_text())
        # Record actual link clicks after application listeners, then render destination separately.
        self.page.evaluate("""() => {document.addEventListener('click', event => {const a=event.target.closest('a[href]');if(!a || event.defaultPrevented)return;const href=a.getAttribute('href');if(href.startsWith('/')){event.preventDefault();window.__destination=href;}},false);} """)
    def follow(self,locator,expected=None):
        """Follow a captured local navigation in the fixture (not a real HTTP request)."""
        self.page.evaluate('window.__destination=null')
        locator.click()
        target=self.page.evaluate('window.__destination')
        self.assertIsNotNone(target)
        if expected is not None:self.assertEqual(expected,target)
        self.go(target)
    def test_brand_and_tooltip_assets_all_views(self):
        """All implemented view variants inherit the brand and one shared Persian tooltip."""
        for path in [*public, '/admin/dashboard', '/admin/articles', '/admin/articles/create',
                     '/admin/articles/1/edit', '/admin/articles/1/preview', '/admin/videos',
                     '/admin/videos/create', '/admin/videos/1/edit', '/admin/videos/1/preview',
                     '/admin/media', '/admin/comments', '/admin/contacts', '/admin/users', '/admin/settings']:
            markup=pages[path]
            self.assertNotIn('همراه رشد', markup, path)
            self.assertIn('مسیر رشد', markup, path)
            soup=BeautifulSoup(markup,'html.parser')
            self.assertEqual(1,len(soup.select('script[src="/js/tooltips.js"]')),path)
            self.assertEqual(1,len(soup.select('link[href="/css/tooltips.css"]')),path)
        self.go('/')
        expect(self.page.locator('.site-header .brand')).to_contain_text('مسیر رشد')
        self.go('/admin/dashboard')
        expect(self.page.locator('.admin-brand')).to_contain_text('مسیر رشد')

    def test_tooltip_pointer_keyboard_and_escape(self):
        """Pointer and keyboard hints are Persian, dismissible and do not move page content."""
        self.go('/admin/dashboard')
        hint=self.page.locator('#gp-tooltip')
        target=self.page.locator('.notification')
        before=target.bounding_box()
        target.hover()
        expect(hint).to_have_text('مشاهده دیدگاه‌های جدید')
        expect(hint).to_be_visible()
        expect(target).to_have_attribute('aria-describedby','gp-tooltip')
        self.assertEqual(before,target.bounding_box())
        self.page.keyboard.press('Escape')
        expect(hint).to_be_hidden()
        self.assertIsNone(target.get_attribute('aria-describedby'))
        self.go('/contact')
        hint=self.page.locator('#gp-tooltip')
        field=self.page.locator('input[name="email"]')
        field.focus()
        expect(hint).to_contain_text('ایمیل')
        self.page.keyboard.type('private@example.invalid')
        self.assertNotIn('private@example.invalid',hint.text_content())
        self.page.keyboard.press('Escape')
        expect(hint).to_be_hidden()

    def test_tooltip_dynamic_rows_and_modal(self):
        """One hint covers dynamic table controls and the native dialog top layer."""
        self.go('/admin/users')
        hint=self.page.locator('#gp-tooltip')
        self.page.locator('#user-rows button').first.hover()
        expect(hint).to_contain_text('مشاهده')
        self.page.locator('#user-create').click()
        field=self.page.locator('#user-form-email')
        field.hover()
        expect(hint).to_contain_text('ایمیل')
        self.assertEqual('user-editor',hint.evaluate("el=>el.closest('dialog').id"))
        self.page.locator('#user-cancel').click()
        expect(hint).to_be_hidden()
        self.go('/admin/articles/create')
        hint=self.page.locator('#gp-tooltip')
        bold=self.page.locator('[data-format="bold"]')
        bold.hover()
        expect(hint).to_have_text('پررنگ کردن متن انتخاب‌شده')
        self.page.keyboard.press('Escape')
        expect(bold).to_have_attribute('title','پررنگ')
        self.page.set_viewport_size({'width':390,'height':844})
        self.go('/contact')
        hint=self.page.locator('#gp-tooltip')
        field=self.page.locator('input[name="email"]')
        field.scroll_into_view_if_needed()
        self.page.mouse.move(1,1)
        field.hover()
        expect(hint).to_be_visible()
        box=hint.bounding_box()
        self.assertIsNotNone(box)
        self.assertGreaterEqual(box['x'],0)
        self.assertLessEqual(box['x']+box['width'],390)

    def test_users_navigation_filter_and_protected_account(self):
        """List members and verify the current manager cannot be changed."""
        self.go('/admin/dashboard')
        self.follow(self.page.locator('.quick-list a[href="/admin/users"]'),'/admin/users')
        expect(self.page.locator('#user-count-all')).to_have_text('۹')
        expect(self.page.locator('#user-count-active')).to_have_text('۸')
        expect(self.page.locator('#user-edit')).to_be_disabled()
        expect(self.page.locator('#user-toggle')).to_be_disabled()
        self.page.locator('#user-role').select_option('USER')
        expect(self.page.locator('#user-rows tr')).to_have_count(7)
        self.page.locator('#user-status').select_option('inactive')
        expect(self.page.locator('#user-rows tr')).to_have_count(1)
        self.page.locator('#user-search').fill('unmatched')
        expect(self.page.locator('#user-empty')).to_be_visible()

    def test_users_staff_only_create_edit_and_toggle(self):
        """Reject duplicate emails and forged ordinary roles; persist only demo staff creation."""
        self.go('/admin/users');self.page.locator('#user-create').click()
        self.assertEqual(['ADMIN','PANEL_USER'],self.page.locator('#user-form-role option').evaluate_all('(nodes)=>nodes.map(n=>n.value)'))
        for field,value in [('first','مدیر'),('last','آزمایشی'),('form-email','account1@example.invalid'),('form-mobile','09120000000')]:
            self.page.locator('#user-'+field).fill(value)
        self.page.locator('#user-form-role').select_option('PANEL_USER')
        self.page.locator('#user-form button[type=submit]').click()
        expect(self.page.locator('#user-form-error')).to_contain_text('ایمیل تکراری')
        self.page.locator('#user-form-email').fill('staff-fixture@example.invalid')
        self.page.locator('#user-form-role').evaluate("el=>{el.add(new Option('user','USER'));el.value='USER'}")
        self.page.locator('#user-form button[type=submit]').click()
        expect(self.page.locator('#user-form-error')).to_contain_text('نقش غیرمجاز')
        self.page.locator('#user-form-role').select_option('PANEL_USER')
        self.page.locator('#user-form button[type=submit]').click()
        expect(self.page.locator('#user-count-all')).to_have_text('۱۰')
        expect(self.page.locator('#user-detail-role')).to_have_text('کاربر پنل')
        self.page.locator('#user-edit').click();self.page.locator('#user-form-role').select_option('ADMIN')
        self.page.locator('#user-form button[type=submit]').click()
        expect(self.page.locator('#user-count-admin')).to_have_text('۲')
        self.page.locator('#user-toggle').click();self.page.locator('#user-confirm-cancel').click()
        expect(self.page.locator('#user-detail-status')).to_have_text('فعال')
        self.page.locator('#user-toggle').click();self.page.locator('#user-confirm-ok').click()
        expect(self.page.locator('#user-detail-status')).to_have_text('غیرفعال')
        self.go('/admin/dashboard');expect(self.page.locator('#dashboard-user-total')).to_have_text('۱۰')
        self.go('/admin/users');expect(self.page.locator('#user-count-all')).to_have_text('۱۰')
        self.page.locator('#user-role').select_option('USER')
        self.page.locator('#user-rows button').first.click();self.page.locator('#user-edit').click()
        expect(self.page.locator('#user-form-role')).to_be_disabled()
        self.assertEqual(['USER'],self.page.locator('#user-form-role option').evaluate_all('(nodes)=>nodes.map(n=>n.value)'))
        self.page.locator('#user-cancel').click()

    def test_users_mobile(self):
        """Account list and modal fit a phone without horizontal overflow."""
        self.page.set_viewport_size({'width':390,'height':844}); self.go('/admin/users')
        self.assertTrue(self.page.evaluate('document.documentElement.scrollWidth <= innerWidth + 1'))
        self.page.locator('#user-create').click();expect(self.page.locator('#user-editor')).to_be_visible()
        self.assertLessEqual(self.page.locator('#user-editor').bounding_box()['width'],390)
        self.page.locator('#user-cancel').click()

    def test_contact_inbox_filters_and_pagination(self):
        """Check shared dashboard links, text-only table, counts, filters, sort and empty state."""
        self.go('/admin/dashboard')
        expect(self.page.locator('#dashboard-contact-total')).to_have_text('۹')
        self.follow(self.page.locator('#recent-messages a'),'/admin/contacts')
        expect(self.page.locator('#contact-rows tr')).to_have_count(8)
        expect(self.page.locator('#contact-count-all')).to_have_text('۹')
        expect(self.page.locator('#contact-count-new')).to_have_text('۳')
        expect(self.page.locator('#contact-count-in_progress')).to_have_text('۲')
        expect(self.page.locator('#contact-count-resolved')).to_have_text('۴')
        expect(self.page.locator('#contact-message')).to_contain_text('فرزندپروری')
        expect(self.page.locator('#contact-rows')).not_to_contain_text('@example.invalid')
        self.page.locator('#contact-next').click()
        expect(self.page.locator('#contact-rows tr')).to_have_count(1)
        self.page.locator('#contact-sort').select_option('old')
        expect(self.page.locator('#contact-rows tr').first).to_contain_text('پرسش عمومی')
        self.page.locator('#contact-new-only').click()
        expect(self.page.locator('#contact-rows tr')).to_have_count(3)
        self.page.locator('#contact-search').fill('zz-unmatched')
        expect(self.page.locator('#contact-empty')).to_be_visible()
        self.page.locator('#contact-status').select_option('')
        self.page.locator('#contact-search').fill('visitor3@example.invalid')
        expect(self.page.locator('#contact-rows tr')).to_have_count(1)
        expect(self.page.locator('#contact-rows tr').first).to_contain_text('بازخورد')

    def test_contact_inbox_save_cancel_and_dashboard_sync(self):
        """Save only fictional status/note; protect edits and render plain text; sync dashboard."""
        self.go('/admin/contacts')
        self.page.locator('#contact-note').fill('یادداشت ذخیره نشده')
        self.page.once('dialog',lambda dialog: dialog.dismiss())
        self.page.locator('#contact-rows tr').nth(1).locator('button').click()
        expect(self.page.locator('#contact-note')).to_have_value('یادداشت ذخیره نشده')
        self.page.locator('#contact-reset').click()
        expect(self.page.locator('#contact-note')).to_have_value('')
        self.page.locator('#contact-note').fill('<img src=x onerror=alert(1)>')
        self.page.locator('#contact-edit-status').select_option('RESOLVED')
        self.page.locator('#contact-review-form button[type=submit]').click()
        expect(self.page.locator('#contact-feedback')).to_contain_text('هیچ پیامی ارسال نشد')
        expect(self.page.locator('#contact-count-new')).to_have_text('۲')
        expect(self.page.locator('#contact-count-resolved')).to_have_text('۵')
        expect(self.page.locator('#contact-detail img')).to_have_count(0)
        self.follow(self.page.locator('.admin-nav a[href="/admin/dashboard"]'),'/admin/dashboard')
        expect(self.page.locator('#dashboard-contact-breakdown')).to_contain_text('۵ رسیدگی‌شده')
        expect(self.page.locator('#recent-messages [data-contact-summary]').first).to_contain_text('رسیدگی‌شده')
        self.follow(self.page.locator('#recent-messages a'),'/admin/contacts')
        expect(self.page.locator('#contact-note')).to_have_value('<img src=x onerror=alert(1)>')
        expect(self.page.locator('#contact-edit-status')).to_have_value('RESOLVED')
        self.page.locator('#contact-rows tr').nth(1).locator('button').click()
        expect(self.page.locator('#contact-email')).to_have_text('ایمیل ثبت نشده')
        self.page.locator('#contact-close').click()
        expect(self.page.locator('#contact-detail')).to_be_hidden()

    def test_contact_inbox_mobile_and_session_isolation(self):
        """Keep the detail form usable on a narrow screen and discard forged personal fields."""
        self.page.set_viewport_size({'width':390,'height':844})
        self.go('/admin/contacts')
        self.assertTrue(self.page.evaluate('document.documentElement.scrollWidth <= innerWidth+1'))
        self.assertTrue(self.page.evaluate("document.querySelector('#contact-rows button').getBoundingClientRect().left >= 0"))
        self.page.locator('#contact-edit-status').select_option('IN_PROGRESS')
        self.page.locator('#contact-review-form button[type=submit]').click()
        expect(self.page.locator('#contact-count-in_progress')).to_have_text('۳')
        self.page.evaluate("sessionStorage.setItem('growthpath-contacts-demo-v1', JSON.stringify({1:{status:'INVALID',note:'x',name:'FORGED'}}))")
        self.go('/admin/contacts')
        expect(self.page.locator('#contact-name')).to_have_text('مراجع نمونه ۱')
        expect(self.page.locator('#contact-edit-status')).to_have_value('NEW')
        expect(self.page.locator('#contact-note')).to_have_value('')
        expect(self.page.locator('#contact-count-new')).to_have_text('۳')
        self.page.locator('#sidebar-toggle').click()
        self.assertTrue(self.page.evaluate("Math.abs(document.querySelector('.sidebar').getBoundingClientRect().bottom-innerHeight)<2"))

    def test_comments_moderation(self):
        """Verify filters, pagination, cancellation and tab-local moderation."""
        self.go('/admin/dashboard')
        self.follow(self.page.locator('.admin-nav a[href="/admin/comments"]'),'/admin/comments')
        expect(self.page.locator('#comment-rows tr')).to_have_count(8)
        self.page.locator('#comment-next').click()
        expect(self.page.locator('#comment-rows tr')).to_have_count(1)
        self.page.locator('#pending-only').click()
        expect(self.page.locator('#comment-rows tr')).to_have_count(3)
        self.page.locator('#comment-rows button').first.click()
        self.page.locator('[data-moderate="APPROVED"]').click()
        self.page.locator('#confirm-no').click()
        expect(self.page.locator('#comment-rows tr')).to_have_count(3)
        self.page.locator('[data-moderate="APPROVED"]').click()
        self.page.locator('#confirm-yes').click()
        expect(self.page.locator('#comment-rows tr')).to_have_count(2)
        self.go('/admin/comments')
        expect(self.page.locator('#count-pending')).to_have_text('۲')
        self.page.locator('#comment-search').fill('علی رضایی')
        self.page.locator('#comment-rows button').click()
        self.page.locator('[data-moderate="DELETE"]').click()
        self.page.locator('#confirm-yes').click()
        expect(self.page.locator('#comment-empty')).to_be_visible()
    def test_settings_navigation_tabs_and_restricted_fields(self):
        """The approved settings scope contains only the four simple configuration groups."""
        self.go('/admin/dashboard')
        self.follow(self.page.locator('.quick-list a[href="/admin/settings"]'),'/admin/settings')
        expect(self.page.locator('.admin-nav a[href="/admin/settings"]')).to_have_attribute('aria-current','page')
        expect(self.page.locator('[data-settings-tab]')).to_have_count(4)
        expect(self.page.locator('[data-settings-panel]:visible')).to_have_count(1)
        expect(self.page.locator('#settings-panel-general')).to_contain_text('لوگوی وب‌سایت')
        expect(self.page.locator('#settings-panel-general')).to_contain_text('فاوآیکون')
        expect(self.page.locator('#settings-panel-general')).to_contain_text('تصویر اصلی صفحه نخست')
        self.page.locator('#settings-tab-contact').click()
        expect(self.page.locator('#settings-panel-contact')).to_be_visible()
        self.page.locator('#settings-tab-social').click()
        expect(self.page.locator('#settings-panel-social')).to_be_visible()
        self.page.locator('#settings-tab-email').click()
        expect(self.page.locator('#settings-panel-email')).to_be_visible()
        self.assertEqual(0,self.page.locator('#settings-panel-general input[name=siteName], #settings-panel-general input[name=siteTitle], #settings-panel-general input[name=siteUrl], #settings-panel-general input[name=defaultLanguage], #settings-panel-general textarea[name=shortDescription]').count())
        markup=pages['/admin/settings']
        for forbidden in ('تنظیمات سئو','تنظیمات پیشرفته','زبان پیش‌فرض','توضیحات کوتاه','عنوان کوتاه','آدرس وب‌سایت'):
            self.assertNotIn(forbidden,markup)

    def test_settings_validation_preview_and_session_save(self):
        """Validate optional email/social settings, preview local assets and save only session data."""
        self.go('/admin/settings')
        self.page.locator('#settings-color-primary').fill('#147d72')
        expect(self.page.locator('#settings-color-primary + output')).to_have_text('#147D72')
        self.assertEqual('#147D72',self.page.locator('#settings-site-preview').evaluate("el=>getComputedStyle(el).getPropertyValue('--settings-primary').trim()"))
        self.page.locator('#settings-tab-email').click()
        expect(self.page.locator('#settings-recipient-email')).to_be_disabled()
        self.page.locator('label[for=settings-email-enabled]').click()
        expect(self.page.locator('#settings-recipient-email')).to_be_enabled()
        self.page.locator('#settings-save').click()
        expect(self.page.locator('#settings-feedback')).to_contain_text('ایمیل معتبر')
        self.page.locator('#settings-recipient-email').fill('team@example.invalid')
        self.page.locator('#settings-tab-social').click()
        self.page.locator('#settings-telegram').fill('http://evil.example/telegram')
        self.page.locator('#settings-save').click()
        expect(self.page.locator('#settings-feedback')).to_contain_text('تلگرام معتبر نیست')
        self.page.locator('#settings-telegram').fill('https://t.me/growthpath_demo')
        self.page.locator('#settings-tab-contact').click()
        self.page.locator('#settings-phone').fill('021-12345678')
        self.page.locator('#settings-contact-email').fill('info@example.invalid')
        self.page.locator('#settings-tab-general').click()
        self.page.locator('#settings-logo-file').set_input_files({'name':'fake-logo.png','mimeType':'text/plain','buffer':b'not-an-image'})
        expect(self.page.locator('#settings-feedback')).to_contain_text('نوع یا حجم مجاز')
        self.page.locator('#settings-logo-file').set_input_files(str(static/'images/hero-kids.webp'))
        expect(self.page.locator('#settings-logo-preview img')).to_be_visible()
        self.page.locator('#settings-banner-file').set_input_files(str(static/'images/hero-kids.webp'))
        expect(self.page.locator('#settings-banner-name')).to_have_text('hero-kids.webp')
        self.assertTrue(self.page.locator('#settings-preview-hero').get_attribute('src').startswith('blob:'))
        self.page.locator('#settings-save').click()
        expect(self.page.locator('#settings-feedback')).to_contain_text('به DMS ارسال نشده‌اند')
        self.go('/admin/settings')
        expect(self.page.locator('#settings-phone')).to_have_value('021-12345678')
        expect(self.page.locator('#settings-email-enabled')).to_be_checked()
        expect(self.page.locator('#settings-recipient-email')).to_have_value('team@example.invalid')
        expect(self.page.locator('#settings-banner-name')).to_have_text('hero-kids.webp')
        self.assertEqual(0,self.page.locator('form[action*="upload"], form[action*="save"]').count())

    def test_settings_mobile_layout_and_keyboard_tabs(self):
        """Settings tabs remain keyboard accessible and the compact form has no mobile overflow."""
        self.page.set_viewport_size({'width':390,'height':844})
        self.go('/admin/settings')
        self.assertTrue(self.page.evaluate('document.documentElement.scrollWidth <= innerWidth+1'))
        self.page.locator('#settings-tab-general').focus()
        self.page.keyboard.press('ArrowLeft')
        expect(self.page.locator('#settings-tab-contact')).to_have_attribute('aria-selected','true')
        self.page.keyboard.press('Home')
        expect(self.page.locator('#settings-tab-general')).to_have_attribute('aria-selected','true')
        self.page.locator('#settings-tab-contact').click()
        self.page.locator('#settings-address').fill('نشانی آزمایشی مرکز')
        self.page.locator('#settings-save').click()
        expect(self.page.locator('#settings-feedback')).to_contain_text('ذخیره شد')
        self.assertTrue(self.page.evaluate('document.documentElement.scrollWidth <= innerWidth+1'))

    def test_sidebar_full_height(self):
        """Shared sidebar reaches viewport bottom on every implemented admin section."""
        for path in ['/admin/dashboard','/admin/articles','/admin/videos','/admin/media','/admin/comments','/admin/contacts','/admin/users','/admin/settings','/admin/articles/create','/admin/videos/create']:
            self.go(path)
            self.assertTrue(self.page.evaluate("Math.abs(document.querySelector('.sidebar').getBoundingClientRect().bottom-innerHeight)<2"),path)
        self.page.set_viewport_size({'width':390,'height':844})
        self.go('/admin/comments')
        self.page.locator('#sidebar-toggle').click()
        self.page.wait_for_timeout(300)
        self.assertTrue(self.page.evaluate("Math.abs(document.querySelector('.sidebar').getBoundingClientRect().bottom-innerHeight)<2"))
    def test_public_navigation(self):
        """Click each public header link and verify the current navigation flag."""
        self.go('/')
        for path in ['/services','/articles','/media','/contact','/']:
            self.follow(self.page.locator(f'.main-nav a[href="{path}"]'),path)
            expect(self.page.locator('.main-nav [aria-current="page"]')).to_have_attribute('href',path)
    def test_internal_links_assets(self):
        """Check every emitted local anchor, fragment and asset in all current views."""
        for path in [*public,'/admin/dashboard','/admin/articles','/admin/articles/create','/admin/articles/1/edit','/admin/articles/1/preview','/admin/videos','/admin/videos/create','/admin/videos/1/edit','/admin/videos/1/preview','/admin/media','/admin/comments','/admin/contacts','/admin/users','/admin/settings']:
            self.go(path)
            for href in self.page.locator('a[href]').evaluate_all('(nodes)=>nodes.map(n=>n.getAttribute("href"))'):
                url=urlsplit(href)
                if url.scheme or url.netloc or href=='#': continue
                dest=url.path or path
                self.assertIn(dest,pages,f'{path} -> {href}')
                if url.fragment: self.assertIn(f'id="{url.fragment}"',pages[dest],href)
            for tag in BeautifulSoup(pages[path],'html.parser').select('img[src],video[src],script[src],link[href]'):
                asset=tag.get('src') or tag.get('href')
                if tag.has_attr('data-cover-fallback'):
                    self.assertRegex(asset, r'^/media/[1-9][0-9]*/cover$')
                    asset = tag['data-cover-fallback']
                if asset.startswith('/'): self.assertTrue((static/asset.lstrip('/')).is_file(),asset)
            self.assertTrue(self.page.evaluate('document.fonts.check("16px Vazirmatn")'))
    def test_service_contact_form(self):
        """Follow service links and confirm the browser submits the selected subject to the server."""
        self.go('/services')
        hrefs=self.page.locator('a[href^="/contact?subject="]').evaluate_all('(nodes)=>nodes.map(n=>n.getAttribute("href"))')
        self.assertEqual(6,len(hrefs))
        for href in hrefs:
            self.go('/services');self.follow(self.page.locator(f'a[href="{href}"]').first,href)
            subject=self.page.evaluate('new URLSearchParams(location.search).get("subject")')
            expect(self.page.locator('#subject-select')).to_have_value(subject)
        self.page.locator('[name=name]').fill('والد آزمایشی');self.page.locator('[name=phone]').fill('09123456789');self.page.locator('[name=message]').fill('پیام آزمایشی')
        # Let production listeners run, then capture the native submit in the offline fixture.
        self.page.evaluate("""() => window.addEventListener('submit', event => {
            const form = event.target;
            window.contactSubmit = {method:form.method, action:form.getAttribute('action'),
                subject:new FormData(form).get('subject'), cancelled:event.defaultPrevented};
            event.preventDefault();
        })""")
        self.page.locator('#contact-message-form button[type=submit]').click()
        self.assertEqual(dict(method='post',action='/contact',subject=subject,cancelled=False),
                         self.page.evaluate('window.contactSubmit'))
    def test_public_articles(self):
        """Check server-bound filter controls and inline article expansion."""
        self.go('/articles');expect(self.page.locator('[data-article-card]:visible')).to_have_count(1)
        expect(self.page.locator('form.magazine-search')).to_have_attribute('method','get')
        expect(self.page.locator('form.magazine-search')).to_have_attribute('action','/articles#articles-list')
        expect(self.page.locator('#article-search')).to_have_attribute('name','q')
        expect(self.page.locator('a.filter-chip').filter(has_text='یادگیری')).to_have_attribute('href','/articles?category=2#articles-list')
        expect(self.page.locator('#clear-article-search')).to_have_attribute('href','/articles#articles-list')
        self.page.locator('a[href="#article-1"]').click()
        expect(self.page.locator('#article-1')).to_have_attribute('open','')
    def test_media_gallery(self):
        """Follow the category URL and verify playback error handling and focus restoration."""
        self.go('/media')
        expect(self.page.locator('[data-media-card]:visible')).to_have_count(3)
        self.follow(self.page.locator('.media-filter-row a[href*="category=2"]'), '/media?category=2#video-gallery')
        expect(self.page.locator('.media-filter-row [aria-current="true"]')).to_have_text('یادگیری')
        expect(self.page.locator('[data-media-card]:visible')).to_have_count(2)
        trigger=self.page.locator('[data-video-open]:visible').first
        cover = trigger.locator('img')
        cover.dispatch_event('error')
        expect(cover).to_have_attribute('src', '/images/hero-kids.webp')
        expect(trigger).to_have_attribute('data-video-src', '/media/1/video')
        trigger.click()
        expect(self.page.locator('#video-modal')).to_be_visible()
        self.page.locator('#media-player').dispatch_event('error')
        expect(self.page.locator('#video-empty')).to_be_visible()
        self.page.keyboard.press('Escape');expect(self.page.locator('#video-modal')).to_be_hidden();expect(trigger).to_be_focused()
    def test_social_placeholders(self):
        """Unconfigured social accounts do not navigate to false destinations."""
        self.go('/contact');links=self.page.locator('.social-links a');self.assertEqual(6,links.count())
        for link in links.all(): expect(link).to_have_attribute('aria-disabled','true')
        before=self.page.url;links.first.dispatch_event('click');self.assertEqual(before,self.page.url)
    def test_dashboard_search(self):
        """Check sample search and the now-implemented settings shortcut."""
        self.go('/admin/dashboard');expect(self.page.locator('.metric')).to_have_count(4)
        self.page.locator('#dashboard-search').fill('zz-no-match');expect(self.page.locator('[data-search-row]:visible')).to_have_count(0)
        self.page.locator('#dashboard-search').fill('');self.assertGreater(self.page.locator('[data-search-row]:visible').count(),0)
        self.follow(self.page.locator('.quick-list a[href="/admin/settings"]'),'/admin/settings')
    def test_revised_dashboard_scope(self):
        """All implemented admin views share the same eight-item phase-one menu; no booking route is exposed."""
        for path in ['/admin/dashboard','/admin/articles','/admin/videos','/admin/media','/admin/comments','/admin/contacts','/admin/users','/admin/settings']:
            self.go(path)
            expect(self.page.locator('.admin-nav .nav-item')).to_have_count(8)
            expect(self.page.locator('.admin-nav a[href="/admin/contacts"]')).to_have_count(1)
            expect(self.page.locator('.admin-nav [data-planned="مدیریت خدمات"]')).to_have_count(0)
            expect(self.page.locator('.admin-nav [data-planned="درخواست‌های مشاوره"]')).to_have_count(0)
        self.go('/admin/dashboard')
        expect(self.page.locator('#recent-messages')).to_contain_text('پیام‌های اخیر مراجعین')
        expect(self.page.locator('.metric')).to_have_count(4)
        expect(self.page.locator('.chart-panel svg.line-chart rect')).to_have_count(30)
        expect(self.page.locator('.distribution-panel')).to_contain_text('۱۳۶')
        self.page.locator('[data-jump="recent-messages"]').click()
        expect(self.page.locator('#recent-messages')).to_have_class(re.compile('highlight-panel'))
        self.follow(self.page.locator('.admin-nav a[href="/admin/contacts"]'),'/admin/contacts')
        expect(self.page.locator('.admin-nav a[href="/admin/contacts"]')).to_have_attribute('aria-current','page')
    def test_contact_message_fields_and_catalogue(self):
        """Public service cards and form options match the enum; no child-age or booking fields."""
        self.go('/contact')
        expect(self.page.locator('#subject-select option')).to_have_count(8)
        self.assertEqual([x['label'] for x in service_types],self.page.locator('#subject-select option').all_text_contents()[1:-1])
        expect(self.page.locator('[name=child-age]')).to_have_count(0)
        expect(self.page.locator('[name=email]')).to_have_attribute('type','email')
        expect(self.page.locator('[name=message]')).to_have_attribute('required','')
        expect(self.page.locator('#contact-message-form')).to_contain_text('ارسال پیام')
        self.go('/services')
        expect(self.page.locator('.service-grid-large .service-card')).to_have_count(6)
        self.assertEqual([x['anchor'] for x in service_types],self.page.locator('.service-grid-large .service-card').evaluate_all('(nodes)=>nodes.map(n=>n.id)'))
    def test_admin_navigation(self):
        """Follow dashboard, create, list, preview, edit and public site links."""
        self.go('/admin/dashboard')
        self.follow(self.page.locator('.quick-list a[href="/admin/articles/create"]'),'/admin/articles/create')
        self.follow(self.page.locator('[data-back-list]').first,'/admin/articles')
        self.follow(self.page.locator('.article-row-title').first,'/admin/articles/1/preview')
        self.follow(self.page.locator('.article-heading a[href="/admin/articles/1/edit"]'),'/admin/articles/1/edit')
        self.assertIn('اعتماد',self.page.locator('[name=title]').input_value())
        self.follow(self.page.locator('.admin-nav a[href="/admin/dashboard"]'),'/admin/dashboard')
        self.follow(self.page.locator('.site-link'),'/')
    def test_admin_filters_pagination(self):
        """Combine filters, change page, then return from editing with pagination intact."""
        self.go('/admin/articles');expect(self.page.locator('.article-table img')).to_have_count(0)
        expect(self.page.locator('[data-article-row]:visible')).to_have_count(5);expect(self.page.locator('#count-articles')).to_have_text('۸')
        self.page.locator('#filter-type').select_option('NEWS');expect(self.page.locator('[data-article-row]:visible')).to_have_count(4)
        self.page.locator('#filter-status').select_option('PUBLISHED');expect(self.page.locator('[data-article-row]:visible')).to_have_count(3)
        self.page.locator('#reset-filters').click();self.page.get_by_role('button',name='صفحه بعد').click()
        expect(self.page.locator('[data-article-row]:visible').first).to_have_attribute('data-id','6')
        self.follow(self.page.locator('[data-article-row]:visible .edit-button').first,'/admin/articles/6/edit');self.follow(self.page.locator('[data-back-list]').first,'/admin/articles')
        expect(self.page.locator('[data-article-row]:visible').first).to_have_attribute('data-id','6')
        self.page.locator('#article-search').fill('zz-unmatched');expect(self.page.locator('#article-empty')).to_be_visible()
    def test_action_dialogs(self):
        """Check modal form destination and operation values, without faking a POST."""
        self.go('/admin/articles')
        for action in ('delete','archive','status'):
            self.page.locator('.more-button').first.click();self.page.locator(f'[data-action={action}]').click()
            expect(self.page.locator('#action-type')).to_have_value(action)
            expect(self.page.locator('#action-form')).to_have_attribute('action','/admin/articles/1/action')
            expect(self.page.locator('#action-form')).to_have_attribute('method','post');self.page.locator('#action-dialog [data-close]').first.click()
        self.page.locator('#new-category').click();expect(self.page.locator('#category-dialog')).to_be_visible()
        expect(self.page.locator('#category-dialog form')).to_have_attribute('action','/admin/articles/categories')
    def test_editor_preview_cover(self):
        """Check escaped Markdown, cover preview/removal and save form contract."""
        self.go('/admin/articles/create');expect(self.page.locator('#article-editor')).to_have_attribute('action','/admin/articles/save')
        for status in ('DRAFT','PUBLISHED'):expect(self.page.locator(f'button[name=status][value={status}]')).to_be_visible()
        self.page.locator('#article-body').fill('**متن**\n- مورد\n<script>alert(1)</script>');self.page.locator('#toggle-preview').click()
        expect(self.page.locator('#editor-preview strong')).to_have_text('متن');expect(self.page.locator('#editor-preview script')).to_have_count(0)
        expect(self.page.locator('#editor-preview')).to_contain_text('<script>alert(1)</script>');self.page.locator('#toggle-preview').click()
        self.page.locator('#cover-file').set_input_files(str(static/'images/hero-kids.webp'))
        expect(self.page.locator('#cover-preview')).to_be_visible();expect(self.page.locator('#cover-name')).to_have_value('hero-kids.webp')
        self.page.locator('#remove-cover').click();expect(self.page.locator('#cover-preview')).to_be_hidden()
    def test_dirty_navigation(self):
        """Discard confirmation retains the intended sidebar destination."""
        self.go('/admin/articles/create');self.page.locator('[name=title]').fill('تغییر ذخیره نشده')
        self.page.locator('.admin-nav a[href="/admin/dashboard"]').click();expect(self.page.locator('#discard-dialog')).to_be_visible()
        self.page.locator('#discard-dialog [data-close]').first.click();self.assertEqual('/admin/articles/create',self.current_path)
        self.page.locator('.admin-nav a[href="/admin/dashboard"]').click();self.follow(self.page.locator('#discard-confirm'),'/admin/dashboard')
    def test_mobile_layout_navigation(self):
        """Check page width at 390px and both responsive menus."""
        self.page.set_viewport_size({'width':390,'height':844})
        for path in [*public,'/admin/dashboard','/admin/articles','/admin/articles/create','/admin/articles/1/edit','/admin/articles/1/preview','/admin/videos','/admin/videos/create','/admin/videos/1/edit','/admin/videos/1/preview','/admin/media','/admin/comments','/admin/contacts','/admin/users','/admin/settings']:
            self.go(path);self.assertTrue(self.page.evaluate('document.documentElement.scrollWidth <= innerWidth + 1'),path)
        self.go('/');self.page.locator('[data-menu-toggle]').click();expect(self.page.locator('[data-menu-toggle]')).to_have_attribute('aria-expanded','true')
        self.follow(self.page.locator('.main-nav a[href="/services"]'),'/services')
        self.go('/admin/dashboard');self.page.locator('#sidebar-toggle').click();expect(self.page.locator('#sidebar-toggle')).to_have_attribute('aria-expanded','true')
        self.page.locator('.sidebar-backdrop').click();expect(self.page.locator('#sidebar-toggle')).to_have_attribute('aria-expanded','false')

    def test_video_navigation_and_list(self):
        """Follow dashboard/sidebar routes, verify active navigation and text-only video columns."""
        self.go('/admin/dashboard');self.follow(self.page.locator('.quick-list a[href="/admin/videos/create"]'),'/admin/videos/create')
        self.follow(self.page.locator('[data-back-list]').first,'/admin/videos')
        expect(self.page.locator('.admin-nav [aria-current="page"]')).to_have_attribute('href','/admin/videos')
        expect(self.page.locator('.article-table img')).to_have_count(0)
        expect(self.page.locator('.article-table thead')).to_contain_text('دیدگاه')
        expect(self.page.locator('#filter-type')).to_have_count(0)
        for key,value in [('total','۸'),('published','۵'),('drafts','۲'),('archived','۱')]:expect(self.page.locator('#count-'+key)).to_have_text(value)
        self.follow(self.page.locator('.article-row-title').first,'/admin/videos/1/preview')
        expect(self.page.locator('#saved-video')).to_be_visible()
        self.follow(self.page.locator('.article-heading a[href="/admin/videos/1/edit"]'),'/admin/videos/1/edit')
        expect(self.page.locator('#video-key')).to_have_value('kids-video')
    def test_video_filters_and_pagination(self):
        """Combined category/state filtering and page restoration mirror the article UX."""
        self.go('/admin/videos');expect(self.page.locator('[data-video-row]:visible')).to_have_count(5)
        self.page.locator('#page-buttons button[aria-label="صفحه ۲"]').click()
        expect(self.page.locator('[data-video-row]:visible').first).to_have_attribute('data-id','6')
        self.follow(self.page.locator('[data-video-row]:visible .edit-button').first,'/admin/videos/6/edit')
        self.follow(self.page.locator('[data-back-list]').first,'/admin/videos')
        expect(self.page.locator('[data-video-row]:visible').first).to_have_attribute('data-id','6')
        self.page.locator('#filter-status').select_option('DRAFT');expect(self.page.locator('[data-video-row]:visible')).to_have_count(2)
        self.page.locator('#filter-category').select_option('فرزندپروری');expect(self.page.locator('[data-video-row]:visible')).to_have_count(1)
        self.page.locator('#video-search').fill('zz-unmatched');expect(self.page.locator('#article-empty')).to_be_visible()
    def test_video_actions(self):
        """Short actions target the selected ID with POST, and categories use their own route."""
        self.go('/admin/videos')
        for action in ('delete','archive','status'):
            self.page.locator('.more-button').first.click();self.page.locator(f'[data-action={action}]').click()
            expect(self.page.locator('#action-type')).to_have_value(action)
            expect(self.page.locator('#action-form')).to_have_attribute('action','/admin/videos/1/action')
            expect(self.page.locator('#action-form')).to_have_attribute('method','post');self.page.locator('#action-dialog [data-close]').first.click()
        self.page.locator('#new-category').click();expect(self.page.locator('#category-dialog form')).to_have_attribute('action','/admin/videos/categories')
    def test_video_picker_and_cover(self):
        """Restrict selection to the caller's media type and preserve the other field."""
        self.go('/admin/videos/create');self.page.locator('[data-pick=video]').click()
        expect(self.page.locator('.picker-card:visible')).to_have_count(3)
        self.page.locator('#picker-search').fill('study');expect(self.page.locator('.picker-card:visible')).to_have_count(1)
        self.page.locator('[data-media-key=study-video]').click();self.page.locator('#picker-confirm').click()
        expect(self.page.locator('#video-key')).to_have_value('study-video');expect(self.page.locator('#duration')).to_have_value('3')
        self.page.locator('[data-pick=image]').click();expect(self.page.locator('.picker-card:visible')).to_have_count(3)
        self.page.locator('[data-media-key=kids-cover]').click();self.page.locator('#picker-confirm').click()
        expect(self.page.locator('#cover-key')).to_have_value('kids-cover');expect(self.page.locator('#cover-preview')).to_be_visible()
        expect(self.page.locator('#video-key')).to_have_value('study-video')
        self.page.locator('#remove-cover').click();expect(self.page.locator('#cover-key')).to_have_value('')
    def test_video_local_file_and_missing_saved_media(self):
        """Local input stays browser-only; invalid type is rejected and saved filename has no URL."""
        self.go('/admin/videos/create');self.page.locator('#video-file').set_input_files(str(static/'videos/demo/kids.mp4'))
        expect(self.page.locator('#video-name')).to_have_value('kids.mp4');expect(self.page.locator('#video-key')).to_have_value('')
        expect(self.page.locator('#video-preview')).to_have_attribute('src',re.compile('^blob:'))
        self.page.locator('#video-file').set_input_files(str(static/'images/hero-kids.webp'))
        expect(self.page.locator('#video-name')).to_have_value('kids.mp4');expect(self.page.locator('#video-info')).to_contain_text('MP4')
        self.page.locator('#remove-video').click();expect(self.page.locator('#video-preview')).to_be_hidden()
        self.go('/admin/videos/9/preview');expect(self.page.locator('#saved-video')).to_have_count(0);expect(self.page.locator('.video-unavailable')).to_contain_text('local.mp4')
    def test_video_editor_validation_and_dirty_navigation(self):
        """Verify publish validation, escaped preview and discard-confirmation destination."""
        self.go('/admin/videos/create');expect(self.page.locator('#video-editor')).to_have_attribute('action','/admin/videos/save')
        self.page.locator('[name=title]').fill('عنوان');self.page.locator('[name=category]').select_option('فرزندپروری')
        self.page.locator('button[name=status][value=PUBLISHED]').click();expect(self.page.locator('#video-info')).to_contain_text('برای انتشار')
        self.page.locator('#video-body').fill('**متن**\n<script>alert(1)</script>');self.page.locator('#toggle-preview').click()
        expect(self.page.locator('#editor-preview strong')).to_have_text('متن');expect(self.page.locator('#editor-preview script')).to_have_count(0)
        self.page.locator('.admin-nav a[href="/admin/articles"]').click();expect(self.page.locator('#discard-dialog')).to_be_visible()
        self.follow(self.page.locator('#discard-confirm'),'/admin/articles')
    def test_video_mobile_picker(self):
        """Check the standalone editor and media modal fit a phone viewport."""
        self.page.set_viewport_size({'width':390,'height':844});self.go('/admin/videos/create')
        self.assertTrue(self.page.evaluate('document.documentElement.scrollWidth <= innerWidth + 1'))
        self.page.locator('[data-pick=video]').click();expect(self.page.locator('#media-picker')).to_be_visible()
        self.assertTrue(self.page.locator('#media-picker').bounding_box()['width']<=390)

    def test_library_navigation_and_shared_catalogue(self):
        """The dashboard and sidebar open the same catalogue used by the video picker."""
        self.go('/admin/dashboard')
        self.follow(self.page.locator('.quick-list a[href="/admin/media"]'),'/admin/media')
        expect(self.page.locator('.admin-nav [aria-current="page"]')).to_have_attribute('href','/admin/media')
        expect(self.page.locator('.library-card')).to_have_count(6)
        expect(self.page.locator('#media-count-video')).to_have_text('۳')
        expect(self.page.locator('#media-count-image')).to_have_text('۳')
        keys=self.page.locator('.library-card').evaluate_all('(nodes)=>nodes.map(n=>n.dataset.mediaKey).sort()')
        self.go('/admin/videos/create')
        self.assertEqual(keys,self.page.locator('.picker-card').evaluate_all('(nodes)=>nodes.map(n=>n.dataset.mediaKey).sort()'))

    def test_library_filter_sort_pagination_details(self):
        """Changing filters clears hidden selections; list mode and paging remain synchronized."""
        self.go('/admin/media')
        self.page.locator('[data-group=video]').click()
        expect(self.page.locator('.library-card:visible')).to_have_count(3)
        self.page.locator('.library-card:visible').first.click()
        expect(self.page.locator('#detail-video')).to_be_visible()
        expect(self.page.locator('#detail-duration')).to_have_text('00:03')
        self.assertTrue(self.page.locator('#detail-download').get_attribute('href').startswith('data:video/mp4'))
        self.page.locator('#media-search').fill('zz-unmatched')
        expect(self.page.locator('#media-empty')).to_be_visible()
        expect(self.page.locator('#media-detail')).to_be_hidden()
        self.page.locator('#media-search').fill('')
        self.page.locator('[data-group=""]').click()
        self.page.locator('#media-sort').select_option('size')
        sizes=self.page.locator('.library-card').evaluate_all('(nodes)=>nodes.map(n=>Number(n.dataset.bytes))')
        self.assertEqual(sizes,sorted(sizes,reverse=True))
        self.page.locator('#media-page-size').select_option('3');self.page.locator('#media-next').click()
        expect(self.page.locator('.library-card:visible')).to_have_count(3)
        expect(self.page.locator('#media-next')).to_be_disabled()
        self.page.locator('#list-view').click();expect(self.page.locator('#media-grid')).to_have_class('library-grid is-list')

    def test_upload_queue_validation_and_no_fake_transfer(self):
        """Validate allowed files, reject invalid/empty files, and never claim an upload."""
        self.go('/admin/media'); self.page.locator('#open-upload').click()
        self.page.locator('#upload-input').set_input_files([
            {'name':'cover.png','mimeType':'image/png','buffer':b'fixture'},
            {'name':'clip.mp4','mimeType':'video/mp4','buffer':b'fixture'},
            {'name':'blocked.exe','mimeType':'application/octet-stream','buffer':b'fixture'},
            {'name':'empty.pdf','mimeType':'application/pdf','buffer':b''},
            {'name':'wrong.png','mimeType':'text/plain','buffer':b'fixture'},
            {'name':'png','mimeType':'image/png','buffer':b'fixture'}])
        expect(self.page.locator('#upload-queue li')).to_have_count(2)
        expect(self.page.locator('#upload-feedback')).to_contain_text('blocked.exe')
        expect(self.page.locator('#upload-feedback')).to_contain_text('empty.pdf')
        expect(self.page.locator('#upload-feedback')).to_contain_text('wrong.png')
        expect(self.page.locator('#upload-feedback')).to_contain_text('png: نوع فایل مجاز نیست')
        self.page.locator('#upload-prepare').click()
        expect(self.page.locator('#upload-feedback')).to_contain_text('هیچ فایلی ارسال یا ذخیره نشده است')
        expect(self.page.locator('#upload-prepare')).to_be_disabled()
        self.page.locator('.queue-remove').first.click();expect(self.page.locator('#upload-queue li')).to_have_count(1)
        self.page.locator('#queue-clear').click();expect(self.page.locator('#upload-prepare')).to_be_disabled()
        self.page.keyboard.press('Escape');expect(self.page.locator('#upload-dialog')).to_be_hidden()
        expect(self.page.locator('#open-upload')).to_be_focused()
        expect(self.page.locator('.library-card')).to_have_count(6)

    def test_upload_drop_limits_and_mobile(self):
        """Mobile layout and drag/drop use the same bounded validation without allocating huge files."""
        self.page.set_viewport_size({'width':390,'height':844}); self.go('/admin/media')
        self.assertTrue(self.page.evaluate('document.documentElement.scrollWidth <= innerWidth+1'))
        self.page.locator('#open-upload').click()
        self.page.evaluate("""() => {const files=new DataTransfer(); for(let i=0;i<11;i++)files.items.add(new File(['x'],`file-${i}.pdf`,{type:'application/pdf'})); document.getElementById('upload-drop').dispatchEvent(new DragEvent('drop',{dataTransfer:files,bubbles:true,cancelable:true}));}""")
        expect(self.page.locator('#upload-queue li')).to_have_count(10)
        expect(self.page.locator('#upload-feedback')).to_contain_text('ظرفیت صف')
        self.page.locator('#queue-clear').click()
        self.page.evaluate("""() => {const files=new DataTransfer();const f=new File(['x'],'large.mp4',{type:'video/mp4'});Object.defineProperty(f,'size',{value:524288001});files.items.add(f);document.getElementById('upload-drop').dispatchEvent(new DragEvent('drop',{dataTransfer:files,bubbles:true,cancelable:true}));}""")
        expect(self.page.locator('#upload-queue li')).to_have_count(0)
        expect(self.page.locator('#upload-feedback')).to_contain_text('حجم فایل نامعتبر')
        self.page.keyboard.press('Escape');expect(self.page.locator('#upload-dialog')).to_be_hidden()

if __name__=='__main__':
    unittest.main(verbosity=2)
