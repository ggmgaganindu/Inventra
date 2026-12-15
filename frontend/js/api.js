const API_BASE = 'http://localhost:8080';
const session = localStorage;
function signOut(){
  ['jwt_token','role','fullName'].forEach(k=>session.removeItem(k));
  location.replace('index.html');
}
function banner(message){
  const box=document.querySelector('#alert');
  box.className='alert alert-danger';
  box.textContent=message;
}
async function apiFetch(endpoint,options={}){
  try{
    const headers=new Headers(options.headers);
    if(session.jwt_token)headers.set('Authorization','Bearer '+session.jwt_token);
    const response=await fetch(API_BASE+endpoint,{...options,headers});
    if(response.status===401 && endpoint!='/api/auth/login')signOut();
    const raw=await response.text();
    let data;
    try{data=JSON.parse(raw)}catch{data=raw}
    if(!response.ok)throw Error(data?.message || String(data || response.statusText));
    return data;
  }catch(e){
    banner(e.message==='Failed to fetch'?'Cannot reach the gateway on port 8080.':e.message);
    throw e;
  }
}
const send=(path,body,method='POST')=>apiFetch(path,{method,body:new URLSearchParams(body)});
