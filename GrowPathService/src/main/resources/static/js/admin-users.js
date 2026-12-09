/** Local account UI prototype. No credentials, real authorization or external requests. */
'use strict';
(() => {
    const $ = id => document.getElementById(id);
    const roleLabels = Object.freeze({USER:'کاربر سایت', ADMIN:'مدیر', PANEL_USER:'کاربر پنل'});
    const staffRoles = ['ADMIN', 'PANEL_USER']; // UI concepts only; PANEL_USER is not an Auth role yet.
    const key = 'growthpath-users-demo-v1';
    const number = n => n.toLocaleString('fa-IR');
    const seed = Array.from({length: 9}, (_, i) => ({id:i+1, first:i === 0 ? 'مدیر' : 'کاربر', last:`نمونه ${number(i+1)}`,
        email:`account${i+1}@example.invalid`, mobile:'', role:i === 0 ? 'ADMIN' : i === 1 ? 'PANEL_USER' : 'USER',
        active:i !== 5, date:`۱۴۰۴/۰۹/${number(20-i)}`}));
    let rows = seed.map(row => ({...row}));
    const normalize = value => String(value).replace(/[يى]/g,'ی').replace(/ك/g,'ک').replace(/\u200c/g,'').trim().toLowerCase();
    const digits = value => String(value).replace(/[۰-۹]/g,c=>String(c.charCodeAt(0)-1776)).replace(/[٠-٩]/g,c=>String(c.charCodeAt(0)-1632));
    const isEmail = value => /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(value) && value.length <= 320;
    const isMobile = value => /^(?:09\d{9}|\+989\d{9})$/.test(value);
    const validName = value => typeof value === 'string' && value.trim().length > 0 && value.length <= 80;
    // Reject malformed stored data, ordinary-account creation, and changes to the current manager.
    try {
        const saved = JSON.parse(sessionStorage.getItem(key));
        if (Array.isArray(saved) && saved.length <= 100 && saved.every(row => row && Number.isSafeInteger(row.id)
            && row.id > 0 && validName(row.first) && validName(row.last) && typeof row.email === 'string' && isEmail(row.email)
            && typeof row.mobile === 'string' && (row.mobile === '' || isMobile(row.mobile)) && Object.hasOwn(roleLabels,row.role)
            && typeof row.active === 'boolean' && typeof row.date === 'string' && row.date.length <= 40)
            && new Set(saved.map(r=>r.id)).size === saved.length && new Set(saved.map(r=>normalize(r.email))).size === saved.length
            && seed.every(original=>saved.some(r=>r.id===original.id && (original.role === 'USER' ? r.role==='USER' : staffRoles.includes(r.role))))
            && saved.every(r=>r.id<=seed.length || staffRoles.includes(r.role))
            && JSON.stringify(saved.find(r=>r.id===1)) === JSON.stringify(seed[0])) rows = saved;
    } catch { /* Corrupt or blocked session storage leaves the sample catalogue intact. */ }
    // Use the same fictional dataset on the dashboard without instantiating the editor.
    if ($('dashboard-user-total')) {
        const active = rows.filter(r=>r.active).length;
        $('dashboard-user-total').textContent=number(rows.length);
        $('dashboard-user-breakdown').textContent=`${number(active)} فعال | ${number(rows.length-active)} غیرفعال`;
    }
    if (!$('user-rows')) return;
    let page = 1, selected = null, editing = null, confirming = null;
    const pageSize = 8;
    const find = id => rows.find(r=>r.id===id);
    const fullName = r => `${r.first} ${r.last}`;
    function persist() {
        try { sessionStorage.setItem(key,JSON.stringify(rows)); return true; } catch { return false; }
    }
    function message(text) { $('user-feedback').textContent = text; }
    function cell(tr,value,dir) {
        const td=document.createElement('td'); td.textContent=value;
        if(dir) td.dir=dir; tr.append(td); return td;
    }
    function pill(td,text,state='') {
        const span=document.createElement('span'); span.className='user-pill '+state; span.textContent=text; td.append(span);
    }
    function avatar() {
        const span=document.createElement('span'); span.className='user-avatar'; span.setAttribute('aria-hidden','true');
        const svg=document.createElementNS('http://www.w3.org/2000/svg','svg'); svg.setAttribute('class','icon');
        const use=document.createElementNS('http://www.w3.org/2000/svg','use'); use.setAttribute('href','#i-users'); svg.append(use); span.append(svg); return span;
    }
    function detail(id) {
        selected=id; const row=find(id); $('user-detail').hidden=!row;
        if(!row) return;
        for(const [field,value] of Object.entries({name:fullName(row),email:row.email,mobile:row.mobile||'—','detail-role':roleLabels[row.role],'detail-status':row.active?'فعال':'غیرفعال',date:row.date})) $('user-'+field).textContent=value;
        $('user-edit').disabled=id===1; $('user-toggle').disabled=id===1;
        $('user-toggle').textContent=row.active?'غیرفعال کردن حساب':'فعال کردن حساب'; $('user-protected').hidden=id!==1;
    }
    function render() {
        const active=rows.filter(r=>r.active).length;
        for(const [k,v] of Object.entries({all:rows.length,active,admin:rows.filter(r=>r.role==='ADMIN').length,inactive:rows.length-active})) $('user-count-'+k).textContent=number(v);
        const q=normalize(digits($('user-search').value)),role=$('user-role').value,status=$('user-status').value;
        const filtered=rows.filter(r=>(!role||r.role===role)&&(!status||(status==='active')===r.active)&&normalize(digits([fullName(r),r.email,r.mobile].join(' '))).includes(q)).sort((a,b)=>a.id===1?-1:b.id===1?1:b.id-a.id); // Keep the protected manager visible initially.
        const max=Math.max(1,Math.ceil(filtered.length/pageSize)); page=Math.max(1,Math.min(max,page)); $('user-rows').replaceChildren();
        for(const row of filtered.slice((page-1)*pageSize,page*pageSize)) {
            const tr=document.createElement('tr'); tr.classList.toggle('selected',row.id===selected);
            const name=cell(tr,''); const wrap=document.createElement('span');wrap.className='user-cell';wrap.append(avatar(),document.createTextNode(fullName(row)));name.append(wrap);
            cell(tr,row.email,'ltr');cell(tr,row.mobile||'—','ltr');pill(cell(tr,''),roleLabels[row.role]);pill(cell(tr,''),row.active?'فعال':'غیرفعال',row.active?'active':'inactive');cell(tr,row.date);
            const btn=document.createElement('button');btn.type='button';btn.className='article-secondary';btn.textContent='مشاهده';btn.setAttribute('aria-label','مشاهده '+fullName(row));btn.setAttribute('aria-pressed',String(row.id===selected));
            btn.addEventListener('click',()=>{detail(row.id);render();$('user-close').focus({preventScroll:true});if(matchMedia('(max-width:1180px)').matches)$('user-detail').scrollIntoView({block:'nearest'});});cell(tr,'').append(btn);$('user-rows').append(tr);
        }
        $('user-empty').hidden=filtered.length!==0;$('user-page').textContent=`صفحه ${number(page)} از ${number(max)} · ${number(filtered.length)} حساب`;
        $('user-prev').disabled=page===1;$('user-next').disabled=page===max;
    }
    function openEditor(id=null) {
        const row=find(id); if(id!==null&&(!row||id===1)) return;
        editing=id; $('user-form').reset(); $('user-form-error').textContent='';
        $('user-editor-title').textContent=row?'ویرایش حساب نمونه':'ایجاد حساب پنل';
        // Ordinary members may be edited but never created or promoted from this UI.
        const role=$('user-form-role'); role.replaceChildren();
        for(const r of row?.role==='USER'?['USER']:staffRoles){const option=document.createElement('option');option.value=r;option.textContent=roleLabels[r];role.append(option);}
        role.disabled=row?.role==='USER';
        if(row){$('user-first').value=row.first;$('user-last').value=row.last;$('user-form-email').value=row.email;$('user-form-mobile').value=row.mobile;role.value=row.role;}
        $('user-form-mobile').required=!row||Boolean(row.mobile);
        $('user-editor').showModal();$('user-first').focus();
    }
    $('user-form').addEventListener('submit',event=>{
        event.preventDefault(); const previous=find(editing),first=$('user-first').value.trim(),last=$('user-last').value.trim(),email=normalize($('user-form-email').value),mobile=digits($('user-form-mobile').value.trim()),role=$('user-form-role').value;
        const allowed=previous?.role==='USER'?['USER']:staffRoles;
        if((editing!==null&&(!previous||editing===1))||!allowed.includes(role)||!validName(first)||!validName(last)||!isEmail(email)||((!previous||mobile)&&!isMobile(mobile))||rows.some(r=>r.id!==editing&&normalize(r.email)===email)||(!previous&&rows.length>=100)) {
            $('user-form-error').textContent='اطلاعات نامعتبر، ایمیل تکراری یا نقش غیرمجاز است.';return;
        }
        const id=previous?.id??Math.max(...rows.map(r=>r.id))+1;
        const record={id,first,last,email,mobile,role,active:previous?.active??true,date:previous?.date??new Intl.DateTimeFormat('fa-IR-u-ca-persian').format(new Date())};
        rows=previous?rows.map(r=>r.id===id?record:r):[...rows,record];
        const saved=persist(); $('user-editor').close();$('user-search').value='';$('user-role').value='';$('user-status').value='';page=1;detail(id);render();message(saved?'تغییر حساب نمونه در نشست ثبت شد؛ هیچ حساب واقعی ایجاد نشد.':'تغییر فقط در صفحه فعلی اعمال شد.');
    });
    $('user-create').addEventListener('click',()=>openEditor());$('user-edit').addEventListener('click',()=>openEditor(selected));
    for(const id of ['user-editor-close','user-cancel']) $(id).addEventListener('click',()=>$('user-editor').close());
    $('user-close').addEventListener('click',()=>{detail(null);render();$('user-search').focus();});
    $('user-toggle').addEventListener('click',()=>{const row=find(selected);if(!row||row.id===1)return;confirming=row.id;$('user-confirm-text').textContent=`${row.active?'غیرفعال':'فعال'} کردن حساب نمونه «${fullName(row)}»؟`;$('user-confirm').showModal();});
    $('user-confirm-cancel').addEventListener('click',()=>$('user-confirm').close());
    $('user-confirm-ok').addEventListener('click',()=>{const row=find(confirming);if(row&&row.id!==1){rows=rows.map(r=>r.id===row.id?{...r,active:!r.active}:r);const saved=persist();detail(row.id);render();message(saved?'وضعیت حساب نمونه در نشست تغییر کرد.':'تغییر فقط در صفحه فعلی اعمال شد.');}$('user-confirm').close();});
    for(const id of ['user-search','user-role','user-status']) $(id).addEventListener(id==='user-search'?'input':'change',()=>{page=1;render();});
    $('user-prev').addEventListener('click',()=>{page--;render();});$('user-next').addEventListener('click',()=>{page++;render();});
    detail(1);render();
})();
