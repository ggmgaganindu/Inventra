import {api, logout} from './api.js';

const page=document.body.dataset.page, $=s=>document.querySelector(s), main=$('main'), dialog=$('dialog');
const pages={dashboard:['Dashboard','grid'],inventory:['Inventory','box-seam'],pos:['Point of sale','shop'],customers:['Customers','people'],suppliers:['Suppliers','truck'],purchases:['Purchases','bag'],reports:['Reports','bar-chart'],employees:['Employees','person-badge']};
const brand='<div class="brand"><i class="bi bi-boxes"></i>Inventra</div>';
const esc=v=>String(v??'').replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const money=v=>Number(v??0).toLocaleString('en-LK',{style:'currency',currency:'LKR'});
const button=(id,label)=>`<button type="button" class="btn btn-primary" id="${id}">${label}</button>`;
const input=(key,label,type='text',attrs='required')=>`<label>${label}<input class="form-control" name="${key}" type="${type}" ${attrs}></label>`;
const select=(key,label,options)=>`<label>${label}<select required class="form-select" name="${key}">${options}</select></label>`;
const opts=(rows,key)=>rows.map(r=>`<option value="${Number(r.id)}">${esc(r[key])}</option>`).join('');
const field=(form,key)=>form.elements.namedItem(key);
const values=form=>Object.fromEntries(new FormData(form));
const card=(title,html)=>`<section><h2>${title}</h2>${html}</section>`;
const metrics=rows=>`<div class="metrics">${rows.map(([k,v])=>`<div class="metric"><small>${k}</small><strong>${v}</strong></div>`).join('')}</div>`;
const table=(cols,rows)=>`<div class="table-responsive"><table class="table mb-0"><thead><tr>${cols.map(c=>`<th>${c}</th>`).join('')}</tr></thead><tbody>${rows.map(row=>`<tr>${row.map(c=>`<td>${c}</td>`).join('')}</tr>`).join('')||`<tr><td class="empty" colspan="${cols.length}">No matching records</td></tr>`}</tbody></table></div>`;
const badge=(label,color)=>`<span class="badge text-bg-${color}">${esc(label)}</span>`;
function notify(message,error=false){
 const el=document.createElement('div');el.className='toast show p-3 text-bg-'+(error?'danger':'success');el.setAttribute('role','status');el.textContent=message;
 (dialog.open?dialog:$('#messages')).append(el);setTimeout(()=>el.remove(),5000);
}
function submit(form,action){
 form.onsubmit=async event=>{event.preventDefault();const btn=event.submitter;if(btn)btn.disabled=true;
 try{await action(values(form))}catch(e){notify(e.message,true)}finally{if(btn)btn.disabled=false}};
}
function formMarkup(fields,label){return `<form><div class="fields">${fields}</div><button class="btn btn-primary mt-3">${label}</button></form>`}
function edit(title,fields,action,record={}){
 dialog.innerHTML=`<div class="bar"><h2 id="dialog-title">${title}</h2><button aria-label="Close" class="btn-close"></button></div>`+formMarkup(fields,'Save');
 const form=dialog.querySelector('form');
 for(const [k,v] of Object.entries(record))if(field(form,k))field(form,k).value=v??'';
 dialog.querySelector('.btn-close').onclick=()=>dialog.close();dialog.showModal();
 submit(form,async data=>{await action(data);dialog.close();notify('Changes saved');await load()});
}
function auth(register=false){
 main.innerHTML=`<section class="auth">${brand}<h1>${register?'Create your account':'Welcome back'}</h1><div class="btn-group my-3">${button('login','Login')}${button('register','Staff registration')}</div>`+
 formMarkup((register?input('fullName','Full name','text','required maxlength="150"'):'')+input('email','Email address','email')+input('password','Password','password',register?'required minlength="8" maxlength="72"':'required'),register?'Create staff account':'Sign in')+'</section>';
 $('#login').onclick=()=>auth();$('#register').onclick=()=>auth(true);
 submit($('form'),async body=>{const result=await api(register?'register':'login',{method:'POST',body});const user=result.user??result;
 if(!result.token||!user.role)throw Error('The authentication response is incomplete.');
 localStorage.setItem('jwt_token',result.token);localStorage.setItem('role',user.role);localStorage.setItem('fullName',user.fullName);location.assign('dashboard.html')});
}
async function dashboard(){
 const [d,sales,low,expiry]=await Promise.all(['dashboard','sales','low','expiry'].map(k=>api(k)));
 return metrics([['Total revenue',money(d.revenue)],['Total sales',+d.salesCount],['Low-stock items',+d.lowStockCount],['Total products',+d.totalProducts]])+
 card('Recent sales',table(['Receipt','Sale date','Payment','Total'],sales.sort((a,b)=>b.saleDate.localeCompare(a.saleDate)).slice(0,8).map(s=>['#'+Number(s.id),esc(s.saleDate.replace('T',' ').slice(0,16)),esc(s.paymentMethod),money(s.totalAmount)])))+
 card('Inventory alerts',table(['Alert','Items','Products'],[['Low stock',low.length,low.map(p=>esc(p.productName)).join(', ')||'—'],['Expiring within 7 days',expiry.length,expiry.map(p=>esc(p.productName)).join(', ')||'—']]));
}
const actionBtn=(key,id,title)=>`<button class="btn btn-outline-secondary btn-sm me-1" data-${key}="${Number(id)}">${title}</button>`;
async function inventory(box){
 const [products,categories]=await Promise.all(['products','categories'].map(k=>api(k)));
 box.innerHTML=card('Product catalogue',`<div class="bar">${input('search','Search name or SKU','search','')}${select('category','Category','<option value="">All categories</option>'+opts(categories,'name'))}${button('add','Add product')}</div><div id="rows"></div>`);
 function draw(){
 const today=new Date();today.setHours(0,0,0,0);const week=new Date(today);week.setDate(week.getDate()+7);
 const q=$('[name=search]').value.toLowerCase(),cat=$('[name=category]').value;
 $('#rows').innerHTML=table(['Product','SKU','Category','Selling price','Stock','Expiry','Actions'],products.filter(p=>(!cat||p.category.id==cat)&&(p.productName+' '+p.sku).toLowerCase().includes(q)).map(p=>{
 const exp=p.expiryDate&&new Date(p.expiryDate+'T00:00:00'), low=p.stockQuantity<=p.reorderLevel;
 return [esc(p.productName),esc(p.sku),esc(p.category.name),money(p.sellingPrice),badge(p.stockQuantity+(low?' · Low':' · In stock'),low?'warning':'success'),exp?badge(p.expiryDate+(exp<today?' · Expired':exp<=week?' · Due soon':''),exp<today?'danger':exp<=week?'warning':'light'):'—',actionBtn('edit',p.id,'Edit')+actionBtn('stock',p.id,'Adjust')]}));
 }
 function product(p){edit(p?'Edit product':'Add product',input('productName','Product name')+input('sku','SKU')+select('categoryId','Category',opts(categories,'name'))+['costPrice','sellingPrice','stockQuantity','reorderLevel'].map((k,i)=>input(k,['Cost price','Selling price','Stock quantity','Reorder level'][i],'number',`required min="0" step="${i<2?'.01':'1'}"`)).join('')+input('expiryDate','Expiry date','date',''),data=>{
 for(const k of ['categoryId','costPrice','sellingPrice','stockQuantity','reorderLevel'])data[k]=Number(data[k]);
 data.expiryDate||=null;return api('products',{method:p?'PUT':'POST',suffix:p?'/'+p.id:'',body:data})
 },p?{...p,categoryId:p.category.id}:{})}
 $('#add').onclick=()=>product();box.oninput=draw;draw();
 $('#rows').onclick=e=>{const {stock,edit:id}=e.target.dataset;if(id)product(products.find(p=>p.id==id));if(stock)edit('Adjust stock',input('delta','Units to add (+) or remove (−)','number'),d=>api('products',{method:'PUT',suffix:`/${stock}/adjust-stock`,query:{delta:d.delta}}))};
}
async function directory(box){
 const supplier=page==='suppliers',rows=await api(page);
 const name=supplier?'supplierName':'name',fields=input(name,supplier?'Supplier name':'Customer name')+(supplier?input('contactPerson','Contact person','text',''):'')+input('email','Email','email','')+input('phone','Phone','tel',supplier?'':'required');
 const save=(body,id)=>api(page,{method:id?'PUT':'POST',suffix:id?'/'+id:'',body});
 box.innerHTML=(supplier?'':card('Register customer',formMarkup(fields,'Register customer')))+card(supplier?'Supplier directory':'Customer directory',(supplier?button('add','Add supplier'):'')+table(['Name','Email','Phone',supplier?'Contact':'Loyalty points',...(supplier?['Actions']:[])],rows.map(r=>[esc(r[name]),esc(r.email),esc(r.phone),esc(supplier?r.contactPerson:r.loyaltyPoints),...(supplier?[actionBtn('edit',r.id,'Edit')+actionBtn('del',r.id,'Delete')]:[])])));
 if(!supplier){submit(box.querySelector('form'),async body=>{await save(body);notify('Customer registered');await load()});return}
 $('#add').onclick=()=>edit('Add supplier',fields,d=>save(d));box.onclick=async e=>{const {edit:id,del}=e.target.dataset;
 if(id)edit('Edit supplier',fields,d=>save(d,id),rows.find(r=>r.id==id));
 if(del&&confirm('Delete this supplier?'))try{await api(page,{method:'DELETE',suffix:'/'+del});notify('Supplier deleted');await load()}catch(err){notify(err.message,true)}};
}


async function order(box){
 const pos=page==='pos';
 const [products,contacts,history]=await Promise.all([api('products'),api(pos?'customers':'suppliers'),pos?[]:api('purchases')]);
 const cart=new Map();
 box.innerHTML=card(pos?'Current sale':'New restock purchase',`<div class="bar">${select('product','Product',opts(products,'productName'))}${input('quantity','Quantity','number','required min="1" step="1" value="1"')}${pos?'':input('cost','Unit cost','number','required min="0" step=".01"')}${button('add','Add item')}</div><div id="cart"></div><hr>`+
 formMarkup(select('contact',pos?'Customer':'Supplier',(pos?'<option value="0">Walk-in customer</option>':'')+opts(contacts,pos?'name':'supplierName'))+(pos?select('payment','Payment method','<option>CASH</option><option>CARD</option>')+'<label><span><input type="checkbox" name="redeem"> Redeem 100 points for 5% off</span></label>':'')+'<div id="totals"></div>',pos?'Checkout':'Record purchase'))+
 (pos?'':card('Purchase history',table(['Order','Date','Supplier','Status','Total cost'],history.map(p=>['#'+Number(p.id),esc(p.purchaseDate),esc(p.supplierName),badge(p.status,p.status==='RECEIVED'?'success':'warning'),money(p.totalCost)]))));
 const form=box.querySelector('form'),product=()=>products.find(p=>p.id==$('[name=product]').value);
 if(!pos){const price=()=>{$('[name=cost]').value=product()?.costPrice??''};price();$('[name=product]').onchange=price}
 function draw(){
 let cents=0;$('#cart').innerHTML=table(['Item','Quantity','Unit price','Amount',''],Array.from(cart.values(),line=>{
 const sum=line.qty*Math.round(line.price*100);cents+=sum;return [esc(line.p.productName),line.qty,money(line.price),money(sum/100),actionBtn('remove',line.p.id,'Remove')]}));
 let discount=0;if(pos){const eligible=contacts.find(c=>c.id==field(form,'contact').value)?.loyaltyPoints>=100;
 const toggle=field(form,'redeem');toggle.disabled=!eligible;if(!eligible)toggle.checked=false;if(toggle.checked)discount=Math.round(cents*.05)}
 $('#totals').innerHTML=(pos?`Discount ${money(discount/100)}<br>`:'')+`<strong>Total ${money((cents-discount)/100)}</strong>`;
 }
 $('#add').onclick=()=>{const p=product(),qty=$('[name=quantity]');if(!p||!qty.reportValidity())return;
 const count=Number(qty.value)+(cart.get(p.id)?.qty||0);if(pos&&count>p.stockQuantity)return notify('Quantity exceeds available stock.',true);
 if(!pos&&!$('[name=cost]').reportValidity())return;
 const price=pos?p.sellingPrice:Number($('[name=cost]').value);
 if(cart.has(p.id)&&cart.get(p.id).price!==price)return notify('Remove the existing line before changing its unit cost.',true);
 cart.set(p.id,{p,qty:count,price});draw()};
 $('#cart').onclick=e=>{if(e.target.dataset.remove){cart.delete(Number(e.target.dataset.remove));draw()}};
 form.onchange=draw;draw();
 submit(form,async d=>{if(!cart.size)throw Error('Add at least one item.');
 const items=Array.from(cart.values(),({p,qty,price})=>({productId:p.id,quantity:qty,...(pos?{productName:p.productName,unitPrice:price}:{unitCost:price})}));
 const body=pos?{customerId:Number(d.contact)||null,paymentMethod:d.payment,redeemPoints:!!d.redeem,items}:{supplierId:Number(d.contact),items};
 const result=await api(pos?'sales':'purchases',{method:'POST',body});cart.clear();draw();notify(pos?'Sale recorded · '+money(result.totalAmount):'Purchase '+result.status);await load()});
}
async function reports(box){
 box.innerHTML=card('Report period',formMarkup(input('from','From','date','')+input('to','Through','date',''),'Apply dates'))+'<div id="report"></div>';
 async function draw(d){if(d.from&&d.to&&d.from>d.to)throw Error('Choose an end date on or after the start date.');
 const query=Object.fromEntries(Object.entries(d).filter(([,v])=>v));
 const [daily,margin,value]=await Promise.all([api('daily',{query}),api('margin',{query}),api('valuation')]);
 $('#report').innerHTML=card('Daily sales',metrics([['Revenue',money(daily.revenue)],['Sales',+daily.salesCount]])+table(['Date','Sales','Revenue'],daily.days.map(r=>[esc(r.date),+r.salesCount,money(r.revenue)])))+
 card('Profit margin',metrics([['Gross profit',money(margin.grossProfit)],['Cost of goods sold',money(margin.costOfGoodsSold)],['Margin',margin.marginPercent==null?'—':Number(margin.marginPercent)+'%']])+table(['Opportunity','Unit cost','Selling price','Margin'],margin.opportunities.map(r=>[esc(r.productName),money(r.unitCost),money(r.sellingPrice),Number(r.marginPercent)+'%'])))+
 card('Current inventory valuation',metrics([['Units',+value.totalUnits],['Cost value',money(value.totalCostValue)],['Potential retail value',money(value.potentialRetailValue)]])+table(['Product','Units','Cost value','Retail value'],value.products.map(r=>[esc(r.productName),+r.stockQuantity,money(r.costValue),money(r.potentialRetailValue)])))}
 submit(box.querySelector('form'),draw);await draw({});
}
async function load(){
 const box=document.createElement('div');$('#content').replaceChildren(box);
 box.innerHTML='<div class="spinner-border text-secondary" role="status"><span class="visually-hidden">Loading records</span></div>';
 try{switch(page){
 case 'dashboard':box.innerHTML=await dashboard();break;
 case 'inventory':await inventory(box);break;
 case 'customers':case 'suppliers':await directory(box);break;
 case 'pos':case 'purchases':await order(box);break;
 case 'reports':await reports(box);break;
 case 'employees':box.innerHTML=card('Employee directory',table(['Name','Email','Role'],(await api('employees')).map(r=>[esc(r.fullName),esc(r.email),esc(r.role)])));break;
 }}catch(e){box.innerHTML=card('Unable to load records',button('retry','Try again'));$('#retry').onclick=load;notify(e.message,true)}
}
if(page==='index')auth();
else if(!localStorage.jwt_token)logout();
else{
 const admin=localStorage.role==='ROLE_ADMIN';
 if(page==='employees'&&!admin)location.replace('dashboard.html');
 else{
 main.insertAdjacentHTML('beforebegin',`<aside>${brand}<nav aria-label="Workspace">${Object.entries(pages).filter(([key])=>key!=='employees'||admin).map(([key,[label,icon]])=>`<a href="${key}.html" ${key===page?'aria-current="page" class="active"':''}><i class="bi bi-${icon}"></i>${label}</a>`).join('')}</nav><footer><small>${esc(localStorage.fullName)}</small><button id="logout"><i class="bi bi-box-arrow-right"></i>Sign out</button></footer></aside>`);
 main.innerHTML=`<header><h1>${pages[page][0]}</h1></header><div id="content"></div>`;$('#logout').onclick=logout;load()
 }}
