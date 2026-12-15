const paths = {
  login: '/api/auth/login', register: '/api/auth/register',
  products: '/api/inventory/products', categories: '/api/inventory/categories',
  low: '/api/inventory/products/low-stock', expiry: '/api/inventory/products/expiring-soon',
  sales: '/api/sales', customers: '/api/customers', employees: '/api/employees',
  suppliers: '/api/procurement/suppliers', purchases: '/api/procurement/purchases',
  dashboard: '/api/procurement/reports/dashboard-summary', daily: '/api/procurement/reports/daily-sales',
  margin: '/api/procurement/reports/profit-margin', valuation: '/api/procurement/reports/inventory-valuation'
};
export function logout() {
  for (const key of ['jwt_token','role','fullName','inventra_token']) localStorage.removeItem(key);
  location.replace('index.html');
}
export async function api(resource, {method='GET', body, suffix='', query={}}={}) {
  const url = new URL(paths[resource] + suffix, 'http://localhost:8080');
  url.search = new URLSearchParams(query);
  const headers = {};
  if (body) headers['Content-Type'] = 'application/json';
  const token = localStorage.getItem('jwt_token');
  if (token) headers.Authorization = 'Bearer ' + token;
  const response = await fetch(url, {headers, method, body: JSON.stringify(body)});
  if (response.status === 401 && !['login','register'].includes(resource)) logout();
  const data = await response.json().catch(() => null);
  if (!response.ok) throw Error(data?.message || data?.error || (response.status === 401 ? 'Check your email and password.' : 'Request failed (' + response.status + ')'));
  return data;
}
