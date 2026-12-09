/** Fictional moderation UI. Render user text with textContent, never HTML. */
'use strict';
(() => {
 const $ = id => document.getElementById(id);
 const labels={PENDING:'در انتظار',APPROVED:'تأیید شده',REJECTED:'رد شده'};
 const seed=[['علی رضایی','مطلب بسیار مفید و کاربردی بود، ممنون.','راهکارهای افزایش تمرکز','مقاله','PENDING'],['مینا احمدی','آیا برای کودکان دبستانی هم قابل استفاده است؟','مدیریت زمان در یادگیری','مقاله','APPROVED'],['سارا محمدی','لطفاً ویدئوهای بیشتری منتشر کنید.','تمرین‌های تقویت اعتماد به نفس','ویدئو','APPROVED'],['محمد نادری','درباره چالش‌های نوجوانی بیشتر توضیح دهید.','چالش‌های نوجوانی','خبر','PENDING'],['الهام موسوی','سپاس از محتوای آموزشی.','نقش خانواده','مقاله','REJECTED'],['رضا کاظمی','لطفاً منبع را اعلام کنید.','آموزش آنلاین','ویدئو','APPROVED'],['فاطمه حیدری','موضوع خوبی انتخاب کرده‌اید.','انگیزه یادگیری','مقاله','APPROVED'],['حسین حسینی','آیا برای بزرگسالان هم کاربرد دارد؟','تکنیک یادگیری','ویدئو','REJECTED'],['کاربر نمونه','ممنون از اطلاع‌رسانی.','خبر آموزشی','خبر','PENDING']].map((a,i)=>({id:i+1,user:a[0],text:a[1],title:a[2],type:a[3],status:a[4],date:`۱۴۰۴/۰۹/${String(20-i).padStart(2,'0')}`}));
 let rows=seed, page=1, selected=null, action=null;
 const key='growthpath-comments-demo-v1';
 try { const saved=JSON.parse(sessionStorage.getItem(key)); if(Array.isArray(saved)) rows=saved; } catch { /* Storage unavailable: retain sample data. */ }
 const normalize=s=>s.replace(/ي/g,'ی').replace(/ك/g,'ک').toLowerCase().trim();
 const number=n=>n.toLocaleString('fa-IR');
 const cell=(tr,text)=>{const td=document.createElement('td');td.textContent=text;tr.append(td);return td;};
 function detail(id){selected=id;const row=rows.find(x=>x.id===id);$('comment-detail').hidden=!row;if(!row)return;for(const [field,value] of Object.entries({user:row.user,text:row.text,content:row.title+' · '+row.type,date:row.date,status:labels[row.status]})) $('detail-'+field).textContent=value;document.querySelectorAll('[data-moderate]').forEach(b=>b.disabled=b.dataset.moderate===row.status);}
 function render(){
  $('count-all').textContent=number(rows.length);for(const status of Object.keys(labels)) $('count-'+status.toLowerCase()).textContent=number(rows.filter(r=>r.status===status).length);
  const q=normalize($('comment-search').value), status=$('comment-status').value,type=$('comment-type').value;
  const filtered=rows.filter(r=>(!status||r.status===status)&&(!type||r.type===type)&&normalize(r.user+' '+r.text+' '+r.title).includes(q)).sort((a,b)=>$('comment-sort').value==='new'?a.id-b.id:b.id-a.id);
  const max=Math.max(1,Math.ceil(filtered.length/8));page=Math.min(page,max);const visible=filtered.slice((page-1)*8,page*8);$('comment-rows').replaceChildren();
  if(!visible.some(r=>r.id===selected))detail(null);
  for(const r of visible){const tr=document.createElement('tr');tr.classList.toggle('selected',r.id===selected);cell(tr,r.user);cell(tr,r.text);cell(tr,r.title+' · '+r.type);cell(tr,r.date);const badge=document.createElement('span');badge.className='comment-state '+r.status;badge.textContent=labels[r.status];cell(tr,'').append(badge);const button=document.createElement('button');button.type='button';button.className='article-secondary';button.textContent='بررسی';button.addEventListener('click',()=>{detail(r.id);render();});cell(tr,'').append(button);$('comment-rows').append(tr);}
  $('comment-empty').hidden=filtered.length>0;$('comment-page').textContent=`صفحه ${number(page)} از ${number(max)} · ${number(filtered.length)} دیدگاه`;$('comment-prev').disabled=page===1;$('comment-next').disabled=page===max;
 }
 for(const id of ['comment-search','comment-status','comment-type','comment-sort']) $(id).addEventListener(id==='comment-search'?'input':'change',()=>{page=1;render();});
 $('pending-only').addEventListener('click',()=>{$('comment-status').value='PENDING';page=1;render();});$('comment-prev').addEventListener('click',()=>{page--;render();});$('comment-next').addEventListener('click',()=>{page++;render();});$('close-detail').addEventListener('click',()=>{detail(null);render();});
 // Require confirmation before mutating the selected fictional record.
 document.querySelectorAll('[data-moderate]').forEach(b=>b.addEventListener('click',()=>{action=b.dataset.moderate;$('confirm-text').textContent=action==='DELETE'?'دیدگاه نمونه حذف شود؟':`وضعیت دیدگاه به «${labels[action]}» تغییر کند؟`;$('comment-confirm').showModal();}));
 $('confirm-no').addEventListener('click',()=>$('comment-confirm').close());$('confirm-yes').addEventListener('click',()=>{if(!rows.some(r=>r.id===selected))return;if(action==='DELETE')rows=rows.filter(r=>r.id!==selected);else if(Object.hasOwn(labels,action))rows=rows.map(r=>r.id===selected?{...r,status:action}:r);try{sessionStorage.setItem(key,JSON.stringify(rows));}catch{/* In-memory state remains usable. */}$('comment-confirm').close();detail(selected);render();$('comment-feedback').textContent='عملیات روی داده نمونه انجام شد.';});render();
})();
