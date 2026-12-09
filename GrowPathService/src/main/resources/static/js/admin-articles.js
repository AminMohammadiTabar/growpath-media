/** Article list filtering, modal actions, Markdown preview and editor lifecycle. */
'use strict';
(() => {
  const $ = id => document.getElementById(id);
  const number = new Intl.NumberFormat('fa-IR');
  const normalize = value => String(value).replace(/ي/g,'ی').replace(/ك/g,'ک').replace(/\u200c/g,'').trim().toLowerCase();
  // Session storage is optional and must never prevent navigation.
  const stateKey = 'growthpath.articles.filters';
  const readState = () => { try { return JSON.parse(sessionStorage.getItem(stateKey) || '{}') || {}; } catch { return {}; } };
  const writeState = value => { try { sessionStorage.setItem(stateKey, JSON.stringify(value)); } catch { /* Optional browser storage. */ } };
  const dialogOpen = dialog => { if (!dialog.open) dialog.showModal(); };
  document.querySelectorAll('dialog [data-close]').forEach(button => button.addEventListener('click', () => button.closest('dialog').close()));

  // Filter and paginate the server-rendered, text-only demonstration rows.
  if ($('article-search')) {
    const rows = [...document.querySelectorAll('[data-article-row]')];
    const search = $('article-search'), type = $('filter-type'), category = $('filter-category'), status = $('filter-status'), size = $('page-size');
    const controls = {search, type, category, status, size};
    const stored = readState();
    Object.entries(controls).forEach(([key, control]) => { if (typeof stored[key] === 'string') { control.value = stored[key]; if (!control.value && key === 'size') control.value = '5'; else if (!control.value && key !== 'search') control.value = ''; } });
    let page = Number.isSafeInteger(stored.page) ? Math.max(1, stored.page) : 1;
    // Keep the selected page across edits; render() clamps it if records were removed.
    $('count-articles').textContent = number.format(rows.filter(r => r.dataset.type === 'ARTICLE').length);
    $('count-news').textContent = number.format(rows.filter(r => r.dataset.type === 'NEWS').length);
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
        && (!type.value || row.dataset.type === type.value) && (!category.value || row.dataset.category === category.value) && (!status.value || row.dataset.status === status.value));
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
    $('reset-filters').addEventListener('click',()=> { search.value=type.value=category.value=status.value=''; page=1; render(); });
    render();

    // Bind the selected record to the short-action confirmation form.
    const dialog = $('action-dialog'), form = $('action-form'), choices = $('action-choices');
    let row;
    document.querySelectorAll('.more-button').forEach(button => button.addEventListener('click', () => {
      row = button.closest('[data-article-row]'); $('action-item').textContent = row.querySelector('.article-row-title').textContent;
      choices.hidden = false; form.hidden = true; dialogOpen(dialog);
    }));
    choices.querySelectorAll('[data-action]').forEach(button => button.addEventListener('click', () => {
      if (!row) return;
      const action = button.dataset.action;
      form.action = `/admin/articles/${encodeURIComponent(row.dataset.id)}/action`;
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

  // The same editor template handles creation and editing.
  const editor=$('article-editor');
  if(editor) {
    const body=$('article-body'), summary=$('summary'), preview=$('editor-preview'), previewButton=$('toggle-preview');
    let dirty=false, objectUrl;
    const markDirty=()=>{dirty=true;};
    editor.addEventListener('input',markDirty); editor.addEventListener('change',markDirty);
    const count=()=>{$('summary-count').textContent=`${number.format(summary.value.length)} / ۵۰۰ کاراکتر`;}; summary.addEventListener('input',count);count();
    document.querySelectorAll('[data-format]').forEach(button=>button.addEventListener('click',()=>{
      if(body.hidden) { previewButton.click(); }
      const start=body.selectionStart,end=body.selectionEnd,selected=body.value.slice(start,end);
      const format=button.dataset.format;
      const value=({heading:`\n## ${selected||'عنوان'}\n`,bold:`**${selected||'متن'}**`,italic:`*${selected||'متن'}*`,list:`\n- ${selected||'مورد'}\n`,quote:`\n> ${selected||'نقل‌قول'}\n`,link:`[${selected||'عنوان پیوند'}](https://example.com)`})[format];
      body.setRangeText(value,start,end,'end');body.focus();markDirty();
    }));
    previewButton.addEventListener('click',()=>{const show=preview.hidden;preview.hidden=!show;body.hidden=show;previewButton.setAttribute('aria-pressed',String(show));previewButton.textContent=show?'بازگشت به ویرایش':'پیش‌نمایش متن';if(show)markdown(preview,body.value);});
    editor.addEventListener('submit', event=>{if(!body.value.trim()){event.preventDefault();body.hidden=false;preview.hidden=true;previewButton.setAttribute('aria-pressed','false');previewButton.textContent='پیش‌نمایش متن';body.focus();body.reportValidity();return;}dirty=false;});
    editor.addEventListener('invalid', event=>{if(event.target===body && body.hidden){body.hidden=false;preview.hidden=true;previewButton.setAttribute('aria-pressed','false');previewButton.textContent='پیش‌نمایش متن';}},true);
    // Preview only: no binary data is uploaded or persisted in this milestone.
    const fileInput=$('cover-file'),drop=$('cover-drop'),cover=$('cover-preview'),coverName=$('cover-name'),info=$('cover-info');
    function selectFile(file) {
      if(!file) return;
      if(!['image/jpeg','image/png','image/webp'].includes(file.type)||file.size>5*1024*1024){info.textContent='فقط تصویر JPG، PNG یا WebP تا ۵ مگابایت مجاز است.';fileInput.value='';return;}
      if(objectUrl) URL.revokeObjectURL(objectUrl); objectUrl=URL.createObjectURL(file);cover.src=objectUrl;cover.hidden=false;coverName.value=file.name.slice(0,255);info.textContent=file.name+' · پیش‌نمایش محلی';markDirty();
    }
    fileInput.addEventListener('change',()=>selectFile(fileInput.files[0]));
    drop.addEventListener('dragover',e=>{e.preventDefault();drop.classList.add('dragging');});drop.addEventListener('dragleave',()=>drop.classList.remove('dragging'));drop.addEventListener('drop',e=>{e.preventDefault();drop.classList.remove('dragging');selectFile(e.dataTransfer.files[0]);});
    $('remove-cover').addEventListener('click',()=>{if(objectUrl)URL.revokeObjectURL(objectUrl);cover.removeAttribute('src');cover.hidden=true;fileInput.value='';coverName.value='';info.textContent='';markDirty();});
    // Route all internal navigation through the same discard dialog; preserve its destination.
    document.querySelectorAll('a[href^="/"]').forEach(link => link.addEventListener('click', event => {
      if (!dirty || link.id === 'discard-confirm' || event.ctrlKey || event.metaKey || event.shiftKey || event.altKey || link.target === '_blank') return;
      event.preventDefault();
      $('discard-confirm').href = link.href;
      dialogOpen($('discard-dialog'));
    }));
    $('discard-confirm').addEventListener('click',()=>{dirty=false;});
    window.addEventListener('pagehide', () => { if (objectUrl) URL.revokeObjectURL(objectUrl); });
    window.addEventListener('beforeunload',event=>{if(dirty){event.preventDefault();event.returnValue='';}});
  }
})();
