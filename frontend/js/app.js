const $=s=>document.querySelector(s), main=$('main'), modal=$('dialog'),page=document.body.dataset.page;
const esc=v=>String(v??'').replaceAll('&','&amp;').replaceAll('<','&lt;').replaceAll('>','&gt;').replaceAll('"','&quot;');
const cash=n=>Number(n).toFixed(2), low=p=>+p.stockQuantity<=+p.reorderLevel;
const pages={dashboard:'Dashboard',inventory:'Inventory',pos:'Point of sale',procurement:'Procurement',customers:'Customers',employees:'Employees',reports:'Reports'};
const admin=session.role==='ROLE_ADMIN';
const get=t=>apiFetch('/api/'+t);
const table=(cols,rows)=>`<div class="scroll"><table><thead><tr>${cols.map(c=>`<th>${c}</th>`).join('')}</tr></thead><tbody>${rows.map(r=>'<tr>'+r.map(c=>`<td>${c}</td>`).join('')+'</tr>').join('')||`<tr><td colspan="${cols.length}">No records yet</td></tr>`}</tbody></table></div>`;
function popup(html){
  modal.innerHTML=`<div class="bar"><strong>INVENTRA</strong><button id="close">Close</button></div><div id="modalError" role="alert"></div>${html}`;
  $('#close').onclick=()=>modal.close();
  modal.showModal();
}
function login(){
  main.className='login';
  main.innerHTML=`<section><strong>INVENTRA</strong><h1>Welcome back</h1><div id="alert" role="alert"></div><form><label>Email<input name="email" type="email" required></label><label>Password<input name="password" type="password" required></label><button class="primary">Sign in</button></form></section>`;
  $('form').onsubmit=async e=>{
    e.preventDefault();
    try{
      const r=await send('/api/auth/login',new FormData(e.target));
      if(!r.jwt_token||!r.role) return banner('Check gateway login response.');
      for(const k of ['jwt_token','role','fullName'])session[k]=r[k];
      location.href='dashboard.html';
    }catch{}
  };
}
async function shell(){
  if(!session.jwt_token)return signOut();
  if(!admin)delete pages.employees;
  if(!pages[page])return location.replace('dashboard.html');
  main.insertAdjacentHTML('beforebegin',`<aside><strong>INVENTRA</strong><nav>${Object.entries(pages).map(([k,v])=>`<a class="${page===k?'active':''}" href="${k}.html">${v}</a>`).join('')}</nav></aside>`);
  main.innerHTML=`<header><h1>${pages[page]}</h1><div class="bar"><details><summary>🔔 Alerts</summary><div id="alerts">Loading…</div></details>${esc(session.fullName)} <span class="badge text-bg-secondary">${admin?'Admin':'Staff'}</span><button id="logout">Log out</button></div></header><div id="alert" role="alert"></div><div id="content"></div>`;
  $('#logout').onclick=async()=>{try{await send('/api/logout',{})}catch{}finally{signOut()}};
  $('details').ontoggle=async()=>{
    if(!$('details').open)return;
    try{$('#alerts').innerHTML=(await get('inventory/notifications/unread')).map(a=>esc(a.message)).join('<br>')||'All clear'}catch{$('#alerts').textContent='Unavailable'}
  };
  if(page==='dashboard'||page==='reports')return summary();
  if(page==='pos')return checkout();
  const groups=page==='procurement'?['suppliers','orders']:[page==='inventory'?'products':page];
  for(const t of groups)await records(t);
}
const labels={name:'Name',price:'Price (LKR)',stockQuantity:'Stock',reorderLevel:'Reorder level',email:'Email',phone:'Phone',supplier:'Supplier',quantity:'Quantity',status:'Status'};
async function records(t){
  const rows=await get(t), box=document.createElement('section');
  const product=t==='products',order=t==='orders';
  const fields=product?['name','price','stockQuantity','reorderLevel']:order?['name','supplier','quantity','status']:['name','email','phone'];
  const title=order?'Purchase order':t[0].toUpperCase()+t.slice(1,-1);
  const label=k=>order&&k==='name'?'Item':labels[k];
  box.innerHTML=`<div class="bar"><h2>${title}s</h2><input type="search" placeholder="Search ${t}" aria-label="Search ${t}"><button class="primary">Add ${title}</button></div><div class="results"></div>`;
  $('#content').append(box);
  const search=box.querySelector('input');
  function draw(){
    const filtered=rows.filter(r=>Object.values(r).join(' ').toLowerCase().includes(search.value.toLowerCase()));
    box.querySelector('.results').innerHTML=table([...fields.map(label),'Actions'],filtered.map(r=>[
      ...fields.map(k=>esc(r[k])+(k==='stockQuantity'&&low(r)?' <mark>LOW STOCK</mark>':'')),
      `<button data-edit="${esc(r.id)}">Edit</button>${product&&!admin?'':`<button class="danger" data-del="${esc(r.id)}">Delete</button>`}`]));
  }
  search.oninput=draw;draw();
  box.onclick=async e=>{
    const d=e.target.dataset;
    if(d.del){
      if(confirm('Delete this record?'))try{await send('/api/'+t+'/'+d.del,{},'DELETE');location.reload()}catch{}
      return;
    }
    if(!d.edit&&!e.target.matches('button.primary'))return;
    const r=rows.find(x=>String(x.id)===d.edit)||{};
    popup(`<h2>${d.edit?'Edit':'Add'} ${title}</h2><form>${fields.map(k=>{
      const numeric=['price','stockQuantity','reorderLevel','quantity'].includes(k);
      const input=k==='status'?`<select name="status">${['Pending','Received','Cancelled'].map(s=>`<option ${s===r.status?'selected':''}>${s}</option>`).join('')}</select>`:
      `<input required maxlength="150" name="${k}" type="${numeric?'number':k==='email'?'email':'text'}" ${numeric?`min="${k==='quantity'?1:0}" step="${k==='price'?'.01':1}"`:''} value="${esc(r[k])}">`;
      return `<label>${label(k)}${input}</label>`
    }).join('')}<button class="primary">Save</button></form>`);
    $('dialog form').onsubmit=async ev=>{
      ev.preventDefault();
      try{await send('/api/'+t+(d.edit?'/'+d.edit:''),new FormData(ev.target),d.edit?'PUT':'POST');location.reload()}
      catch(err){$('#modalError').textContent=err.message}
    };
  };
}
async function summary(){
  const [products,sales]=await Promise.all([get('products'),get('sales')]);
  const sum=arr=>cash(arr.reduce((s,r)=>s+Number(r.total),0));
  const stats={'Revenue (LKR)':sum(sales),'Total sales':sales.length,'Low stock':products.filter(low).length,'Total products':products.length};
  $('#content').innerHTML=`<div class="cards">${Object.entries(stats).map(([k,v])=>`<section>${k}<b>${v}</b></section>`).join('')}</div>`;
  if(page==='reports'){
    $('#content').insertAdjacentHTML('beforeend',`<section><div class="bar"><h2>Sales history · LKR</h2><button id="print">Print</button></div>${table(['Receipt','Date','Items','Discount','Total'],sales.reverse().map(s=>[s.id,s.date,s.items,s.discount,s.total].map(esc)))}</section>`);
    $('#print').onclick=()=>window.print();return;
  }
  const days=Array.from({length:7},(_,i)=>{
    const d=new Date();d.setDate(d.getDate()+i-6);
    return [d.getFullYear(),String(d.getMonth()+1).padStart(2,'0'),String(d.getDate()).padStart(2,'0')].join('-');
  });
  const totals=days.map(d=>sum(sales.filter(s=>s.date===d)));
  $('#content').insertAdjacentHTML('beforeend',`<section><h2>Daily revenue · Last 7 days</h2><div class="plot">${table(['Date','LKR'],days.map((d,i)=>[d,totals[i]]))}</div></section>`);
  const script=document.createElement('script');
  script.src='https://cdn.jsdelivr.net/npm/chart.js@4.4.7/dist/chart.umd.min.js';
  script.onload=()=>{
    $('.plot').innerHTML='<canvas aria-label="Seven days of sales revenue"></canvas>';
    new Chart($('canvas'),{type:'bar',data:{labels:days.map(d=>d.slice(5)),datasets:[{label:'LKR',data:totals,backgroundColor:'#087664',borderRadius:6}]},options:{maintainAspectRatio:false,scales:{y:{beginAtZero:true}}}});
  };
  document.head.append(script);
}

async function checkout(){
  const products=await get('products'),cart=new Map();
  $('#content').innerHTML='<section><div class="bar"><select id="item" aria-label="Product">'+products.map((p,i)=>'<option value="'+i+'">'+esc(p.name)+' · '+cash(p.price)+' LKR · '+Number(p.stockQuantity)+' left</option>').join('')+'</select><button id="add">Add to cart</button></div><div id="cart"></div><label>Discount (LKR)<input id="discount" type="number" min="0" step=".01" value="0"></label><p id="total"></p><button class="primary" id="sale">Complete Sale</button></section>';
  function draw(){
    let cents=0;
    $('#cart').innerHTML=table(['Item','Quantity','Amount'],Array.from(cart,([i,q])=>{
      const p=products[i],amount=Math.round(p.price*100)*q;
      cents+=amount;
      return [esc(p.name),'<button data-minus="'+i+'">−</button> '+q+' <button data-plus="'+i+'">+</button>',cash(amount/100)];
    }));
    const discount=Math.round($('#discount').value*100);
    $('#total').textContent='Subtotal '+cash(cents/100)+' · Total LKR '+cash((cents-discount)/100);
    $('#sale').disabled=!cart.size||discount>cents||!$('#discount').checkValidity();
  }
  function adjust(i,n){
    const q=(cart.get(i)||0)+n;
    if(!products[i]||q>+products[i].stockQuantity)return banner('Insufficient stock.');
    if(q)cart.set(i,q);else cart.delete(i);
    draw();
  }
  $('#add').onclick=()=>adjust(+$('#item').value,1);
  $('#cart').onclick=e=>{
    const d=e.target.dataset;
    if(d.plus)adjust(+d.plus,1);
    if(d.minus)adjust(+d.minus,-1);
  };
  $('#discount').oninput=draw;
  $('#sale').onclick=async()=>{
    const f={discount:$('#discount').value||'0'};
    cart.forEach((q,i)=>f['qty_'+products[i].id]=q);
    $('#sale').disabled=true;
    try{
      const s=await send('/api/sales',f);
      popup('<h2>Receipt #'+esc(s.id)+'</h2><p>'+esc(s.date)+'</p><p>'+esc(s.items)+'</p><p>Subtotal '+cash(s.subtotal)+' · Discount '+cash(s.discount)+'</p><b>Total LKR '+cash(s.total)+'</b><p><button id="print">Print receipt</button></p>');
      $('#print').onclick=()=>window.print();
      modal.onclose=()=>location.reload();
    }catch{draw()}
  };
  draw();
}
const bootstrap=document.createElement('link');
bootstrap.rel='stylesheet';
bootstrap.href='https://cdn.jsdelivr.net/npm/bootstrap@5.3.3/dist/css/bootstrap.min.css';
document.head.prepend(bootstrap);
if(page==='index')login();else shell().catch(e=>banner(e.message));
