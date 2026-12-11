/** Video list filtering, short actions and escaped Markdown preview. */
'use strict';
(() => {
  const $ = id => document.getElementById(id);
  const number = new Intl.NumberFormat('fa-IR');
  const normalize = value => String(value).replace(/ي/g,'ی').replace(/ك/g,'ک').replace(/\u200c/g,'').trim().toLowerCase();
  // Session storage is optional and must never prevent navigation.
  const stateKey = 'growthpath.videos.filters';
  const readState = () => { try { return JSON.parse(sessionStorage.getItem(stateKey) || '{}') || {}; } catch { return {}; } };
  const writeState = value => { try { sessionStorage.setItem(stateKey, JSON.stringify(value)); } catch { /* Optional browser storage. */ } };
  const dialogOpen = dialog => { if (!dialog.open) dialog.showModal(); };
  document.querySelectorAll('dialog [data-close]').forEach(button => button.addEventListener('click', () => button.closest('dialog').close()));

  // Filter and paginate the server-rendered, text-only demonstration rows.
  if ($('video-search')) {
    const rows = [...document.querySelectorAll('[data-video-row]')];
    const search = $('video-search'), category = $('filter-category'), status = $('filter-status'), size = $('page-size');
    const controls = {search, category, status, size};
    const stored = readState();
    Object.entries(controls).forEach(([key, control]) => { if (typeof stored[key] === 'string') { control.value = stored[key]; if (!control.value && key === 'size') control.value = '5'; else if (!control.value && key !== 'search') control.value = ''; } });
    let page = Number.isSafeInteger(stored.page) ? Math.max(1, stored.page) : 1;
    // Keep the selected page across edits; render() clamps it if records were removed.
    $('count-total').textContent = number.format(rows.length);
    $('count-archived').textContent = number.format(rows.filter(r => r.dataset.status === 'ARCHIVED').length);
    $('count-published').textContent = number.format(rows.filter(r => r.dataset.status === 'PUBLISHED').length);
    $('count-drafts').textContent = number.format(rows.filter(r => r.dataset.status === 'DRAFT').length);
    document.querySelectorAll('[data-number]').forEach(cell => { cell.textContent = number.format(Number(cell.dataset.number)); });
    // Build accessible pagination controls without HTML injection.
    const makeButton = (text, target, disabled, current = false, label = text) => {
      const button = document.createElement('button'); button.type = 'button'; button.className = 'page-btn' + (current ? ' current' : '');
      button.textContent = text; button.disabled = disabled; button.setAttribute('aria-label', label);
      if (current) button.setAttribute('aria-current','page');
      button.addEventListener('click', () => { page = target; render(); }); return button;
    };
    function render() {
      const q = normalize(search.value), pageSize = Number(size.value) || 5;
      const filtered = rows.filter(row => (!q || normalize(row.querySelector('.article-row-title').textContent + ' ' + row.dataset.summary).includes(q))
        && (!category.value || row.dataset.category === category.value) && (!status.value || row.dataset.status === status.value));
      const pages = Math.max(1, Math.ceil(filtered.length / pageSize)); page = Math.min(page, pages);
      rows.forEach(row => row.hidden = true);
      filtered.slice((page-1)*pageSize, page*pageSize).forEach(row => row.hidden = false);
      $('article-empty').hidden = filtered.length !== 0;
      $('page-info').textContent = filtered.length ? `نمایش ${number.format((page-1)*pageSize+1)} تا ${number.format(Math.min(page*pageSize, filtered.length))} از ${number.format(filtered.length)} مورد` : '۰ مورد';
      const nav = $('page-buttons'); nav.replaceChildren(makeButton('‹',page-1,page===1,false,'صفحه قبل'));
      for(let i=1;i<=pages;i++) nav.append(makeButton(number.format(i),i,false,i===page,`صفحه ${number.format(i)}`));
      nav.append(makeButton('›',page+1,page===pages,false,'صفحه بعد'));
      writeState({...Object.fromEntries(Object.entries(controls).map(([k,c])=>[k,c.value])),page});
    }
    Object.values(controls).forEach(control => control.addEventListener(control === search ? 'input' : 'change', () => { page=1; render(); }));
    $('reset-filters').addEventListener('click',()=> { search.value=category.value=status.value=''; page=1; render(); });
    render();

    // Bind the selected record to the short-action confirmation form.
    const dialog = $('action-dialog'), form = $('action-form'), choices = $('action-choices');
    let row;
    document.querySelectorAll('.more-button').forEach(button => button.addEventListener('click', () => {
      row = button.closest('[data-video-row]'); $('action-item').textContent = row.querySelector('.article-row-title').textContent;
      choices.hidden = false; form.hidden = true; dialogOpen(dialog);
    }));
    choices.querySelectorAll('[data-action]').forEach(button => button.addEventListener('click', () => {
      if (!row) return;
      const action = button.dataset.action;
      form.action = `/admin/videos/${encodeURIComponent(row.dataset.id)}/action`;
      $('action-type').value = action; $('status-field').hidden = action !== 'status'; $('action-status').value = row.dataset.status;
      $('action-description').textContent = action === 'delete' ? 'این محتوا از فهرست نمونه حذف می‌شود. از حذف آن مطمئن هستید؟' : action === 'archive' ? 'آیا این محتوا را بایگانی می‌کنید؟' : 'وضعیت جدید محتوا را انتخاب کنید.';
      $('action-confirm').classList.toggle('article-danger',action==='delete');
      $('action-confirm').textContent = action==='delete'?'تأیید حذف':action==='archive'?'تأیید بایگانی':'ثبت وضعیت';
      choices.hidden = true; form.hidden = false; (action==='status'?$('action-status'):$('action-confirm')).focus();
    }));
    $('new-category').addEventListener('click',()=>dialogOpen($('category-dialog')));
  }

  // Small Markdown preview: build DOM nodes; never insert untrusted HTML.
  function inline(target, text) {
    const pattern = /(\*\*[^*\n]+\*\*|\*[^*\n]+\*|\[[^\]\n]+\]\(https?:\/\/[^\s)]+\))/g;
    let cursor = 0;
    for (const match of text.matchAll(pattern)) {
      target.append(document.createTextNode(text.slice(cursor,match.index)));
      const value=match[0]; let element;
      if(value.startsWith('**')) { element=document.createElement('strong'); element.textContent=value.slice(2,-2); }
      else if(value.startsWith('*')) { element=document.createElement('em'); element.textContent=value.slice(1,-1); }
      else { const parts=value.match(/^\[(.*?)\]\((.*?)\)$/); element=document.createElement('a'); element.textContent=parts[1]; element.href=parts[2]; element.target='_blank'; element.rel='noopener noreferrer'; }
      target.append(element); cursor=match.index+value.length;
    }
    target.append(document.createTextNode(text.slice(cursor)));
  }
  function markdown(target, text) {
    target.replaceChildren(); let list;
    for (const line of text.split(/\r?\n/)) {
      if(line.startsWith('- ')) { if(!list) { list=document.createElement('ul');target.append(list); } const li=document.createElement('li');inline(li,line.slice(2));list.append(li);continue; }
      list=null; if(!line.trim()) continue;
      const heading=line.match(/^(#{1,3})\s+(.+)$/); const quote=line.startsWith('> ');
      const node=document.createElement(heading?(heading[1].length===1?'h2':'h3'):quote?'blockquote':'p');
      inline(node,heading?heading[2]:quote?line.slice(2):line);target.append(node);
    }
    if(!target.childNodes.length) target.textContent='هنوز متنی وارد نشده است.';
  }
  if ($('saved-preview')) { const target=$('saved-preview');markdown(target,target.textContent); }

  // Editor state holds browser-only object URLs. Only names and allowlisted IDs are submitted.
  const editor = $('video-editor');
  if (editor) {
    const liveMedia = editor.hasAttribute('data-live-media');
    const body = $('video-body'), summary = $('summary'), preview = $('editor-preview'), toggle = $('toggle-preview');
    let dirty = false;
    const markDirty = () => { dirty = true; };
    editor.addEventListener('input', markDirty); editor.addEventListener('change', markDirty);
    const count = () => { $('summary-count').textContent = `${number.format(summary.value.length)} / ۵۰۰ کاراکتر`; };
    summary.addEventListener('input', count); count();
    // Build Markdown from explicit toolbar operations; output is rendered with text nodes.
    document.querySelectorAll('[data-format]').forEach(button => button.addEventListener('click', () => {
      if (body.hidden) toggle.click();
      const start = body.selectionStart, end = body.selectionEnd, selected = body.value.slice(start,end);
      const value = ({heading:`\n## ${selected||'عنوان'}\n`,bold:`**${selected||'متن'}**`,italic:`*${selected||'متن'}*`,list:`\n- ${selected||'مورد'}\n`,quote:`\n> ${selected||'نقل‌قول'}\n`,link:`[${selected||'عنوان پیوند'}](https://example.com)`})[button.dataset.format];
      body.setRangeText(value,start,end,'end'); body.focus(); markDirty();
    }));
    toggle.addEventListener('click', () => { const show=preview.hidden; preview.hidden=!show; body.hidden=show; toggle.setAttribute('aria-pressed',String(show)); toggle.textContent=show?'بازگشت به ویرایش':'پیش‌نمایش متن'; if(show) markdown(preview,body.value); });
    const media = {
      video:{input:$('video-file'),drop:$('video-drop'),view:$('video-preview'),key:$('video-key'),name:$('video-name'),info:$('video-info'),url:null,limit:1024**3,types:['video/mp4']},
      image:{input:$('cover-file'),drop:$('cover-drop'),view:$('cover-preview'),key:$('cover-key'),name:$('cover-name'),info:$('cover-info'),url:null,limit:5*1024**2,types:['image/jpeg','image/png','image/webp']}
    };
    // Clear previous object URLs and player state when replacing or removing a selection.
    function clearSource(kind) {
      const m=media[kind]; if(kind==='video') m.view.pause();
      m.view.removeAttribute('src'); if(kind==='video') m.view.load(); m.view.hidden=true;
      if(m.url) URL.revokeObjectURL(m.url); m.url=null;
    }
    function setDuration(value) {
      const seconds=Number.isFinite(value)&&value>=0&&value<=86400?Math.round(value):0;
      $('duration').value=String(seconds); $('video-duration').textContent=seconds?`مدت: ${Math.floor(seconds/60)}:${String(seconds%60).padStart(2,'0')}`:'مدت: نامشخص';
    }
    function select(kind, {key='', name, url, seconds=0, local=false}) {
      const m=media[kind]; clearSource(kind);
      m.key.value=key; m.name.value=name; m.info.textContent=name+(local?' · فقط پیش‌نمایش محلی':liveMedia?'':' · فایل نمونه کتابخانه');
      if(local) m.url=url; else if(m.input) m.input.value='';
      if(kind==='video') setDuration(seconds);
      m.view.src=url; m.view.hidden=false; markDirty();
    }
    function localFile(kind,file) {
      if(!file) return;
      const m=media[kind];
      const extension=kind==='video'?/\.mp4$/i:/\.(jpe?g|png|webp)$/i;
      if(!m.types.includes(file.type)||!extension.test(file.name)||file.size===0||file.size>m.limit||file.name.length>255) {
        m.info.textContent=kind==='video'?'فقط MP4 معتبر تا ۱ گیگابایت مجاز است.':'فقط JPG، PNG یا WebP تا ۵ مگابایت مجاز است.';m.input.value='';return;
      }
      select(kind,{name:file.name,url:URL.createObjectURL(file),local:true});
    }
    for (const [kind,m] of Object.entries(media)) {
      if (m.input) {
        m.input.addEventListener('change',()=>localFile(kind,m.input.files[0]));
        m.drop.addEventListener('dragover',e=>{e.preventDefault();m.drop.classList.add('dragging');});
        m.drop.addEventListener('dragleave',()=>m.drop.classList.remove('dragging'));
        m.drop.addEventListener('drop',e=>{e.preventDefault();m.drop.classList.remove('dragging');localFile(kind,e.dataTransfer.files[0]);});
      }
      $(kind==='video'?'remove-video':'remove-cover').addEventListener('click',()=>{clearSource(kind);m.key.value=m.name.value=m.info.textContent='';if(m.input)m.input.value='';if(kind==='video')setDuration(0);markDirty();});
      m.view.addEventListener('error',()=>{ if(m.view.hasAttribute('src')) m.info.textContent='پیش‌نمایش فایل در این مرورگر ممکن نیست؛ فایل دیگری انتخاب کنید.'; });
    }
    // The local duration is advisory metadata, not trusted DMS metadata.
    media.video.view.addEventListener('loadedmetadata',()=>{if(media.video.url || liveMedia && Number($('duration').value) === 0) setDuration(media.video.view.duration);});
    // The picker enforces the requested type, with explicit confirmation and no unsafe HTML insertion.
    const picker=$('media-picker'), cards=[...picker.querySelectorAll('[data-media-key]')], search=$('picker-search'), confirm=$('picker-confirm');
    let kind, chosen;
    function showCards() {
      let visible=0;
      cards.forEach(card=>{card.hidden=card.dataset.kind!==kind||!normalize(card.dataset.name).includes(normalize(search.value));if(!card.hidden)visible++;});
      if(chosen?.hidden) chosen=null;
      cards.forEach(card=>card.setAttribute('aria-pressed',String(card===chosen)));
      confirm.disabled=!chosen; $('picker-selected').textContent=chosen?chosen.dataset.name:'فایلی انتخاب نشده است.'; $('picker-empty').hidden=visible!==0;
    }
    document.querySelectorAll('[data-pick]').forEach(button=>button.addEventListener('click',()=>{kind=button.dataset.pick;chosen=null;search.value='';$('picker-kind').textContent=kind==='video'?'ویدئوها':'تصاویر';showCards();dialogOpen(picker);search.focus();}));
    search.addEventListener('input',showCards);
    cards.forEach(card=>card.addEventListener('click',()=>{if(card.hidden||card.dataset.kind!==kind)return;chosen=card;showCards();}));
    confirm.addEventListener('click',()=>{if(!chosen||chosen.dataset.kind!==kind)return;const d=chosen.dataset;select(kind,{key:d.mediaKey,name:d.name,url:d.url,seconds:Number(d.seconds)});picker.close();});
    // Draft may omit a video; publish must have a selection. Server repeats the validation.
    editor.addEventListener('submit',event=>{if(event.submitter?.value==='PUBLISHED'&&!(liveMedia?media.video.key.value:media.video.name.value)){event.preventDefault();media.video.info.textContent='برای انتشار یک فایل ویدئو انتخاب کنید.';(media.video.input || document.querySelector('[data-pick="video"]')).focus();return;}dirty=false;});
    document.querySelectorAll('a[href^="/"]').forEach(link=>link.addEventListener('click',event=>{if(!dirty||link.id==='discard-confirm'||event.ctrlKey||event.metaKey||event.shiftKey||event.altKey||link.target==='_blank')return;event.preventDefault();$('discard-confirm').href=link.href;dialogOpen($('discard-dialog'));}));
    $('discard-confirm').addEventListener('click',()=>{dirty=false;});
    window.addEventListener('beforeunload',event=>{if(dirty){event.preventDefault();event.returnValue='';}});
    window.addEventListener('pagehide',()=>Object.values(media).forEach(m=>{if(m.url)URL.revokeObjectURL(m.url);}));
  }
})();
