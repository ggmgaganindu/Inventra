const API = 'http://localhost:8080';
let token = localStorage.getItem('inventra_token') || '';
const $ = (s) => document.querySelector(s);
function session() { $('#session').textContent = token ? 'JWT active' : 'Not signed in'; }
function notice(message, bad = false) { const n = $('#notice'); n.textContent = message; n.className = `alert ${bad ? 'alert-danger' : 'alert-success'}`; }
async function api(path, options = {}) {
  const headers = { ...(options.body ? {'Content-Type':'application/json'} : {}), ...(token ? {Authorization:`Bearer ${token}`} : {}), ...(options.headers || {}) };
  const response = await fetch(API + path, {...options, headers});
  const raw = await response.text(); let data; try { data = raw ? JSON.parse(raw) : null; } catch { data = raw; }
  if (!response.ok) throw new Error(data?.message || data?.error || `${response.status} ${response.statusText}`);
  return data;
}
async function run(action) { try { const result = await action(); notice('Request completed.'); return result; } catch (e) { notice(e.message, true); throw e; } }
function formData(form) { return Object.fromEntries(new FormData(form).entries()); }
function show(selector, title, value) { if (selector === '#inventoryResult') $('#inventoryTitle').textContent = title; $(selector).textContent = JSON.stringify(value, null, 2); }
$('#loginForm').addEventListener('submit', async e => { e.preventDefault(); try { const r = await run(() => api('/api/auth/login', {method:'POST', body:JSON.stringify(formData(e.currentTarget))})); token = r.token; localStorage.setItem('inventra_token', token); session(); } catch {} });
$('#registerForm').addEventListener('submit', async e => { e.preventDefault(); try { const r = await run(() => api('/api/auth/register', {method:'POST', body:JSON.stringify(formData(e.currentTarget))})); token = r.token; localStorage.setItem('inventra_token', token); session(); } catch {} });
$('#saleForm').addEventListener('submit', async e => { e.preventDefault(); const f=formData(e.currentTarget); const body={paymentMethod:f.paymentMethod, items:[{productId:Number(f.productId),productName:f.productName,quantity:Number(f.quantity),unitPrice:Number(f.unitPrice)}]}; try { show('#salesResult','Sales',await run(()=>api('/api/sales',{method:'POST',body:JSON.stringify(body)}))); } catch {} });
$('#supplierForm').addEventListener('submit', async e => { e.preventDefault(); try { show('#procurementResult','Suppliers',await run(()=>api('/api/procurement/suppliers',{method:'POST',body:JSON.stringify(formData(e.currentTarget))}))); } catch {} });
const actions={inventory:['Products','/api/inventory/products','#inventoryResult'],categories:['Categories','/api/inventory/categories','#inventoryResult'],lowStock:['Low stock','/api/inventory/products/low-stock','#inventoryResult'],expiring:['Expiring soon','/api/inventory/products/expiring-soon','#inventoryResult'],sales:['Sales','/api/sales','#salesResult'],suppliers:['Suppliers','/api/procurement/suppliers','#procurementResult'],purchases:['Purchases','/api/procurement/purchases','#procurementResult'],dashboard:['Dashboard summary','/api/procurement/reports/dashboard-summary','#procurementResult'],valuation:['Inventory valuation','/api/procurement/reports/inventory-valuation','#procurementResult'],profit:['Profit margin','/api/procurement/reports/profit-margin','#procurementResult'],daily:['Daily sales','/api/procurement/reports/daily-sales','#procurementResult']};
document.addEventListener('click', async e => { const action=e.target.closest('[data-action]')?.dataset.action; if(!action||!actions[action]) return; const [title,path,target]=actions[action]; try { show(target,title,await run(()=>api(path))); } catch {} });
session();
