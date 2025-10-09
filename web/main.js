const qs = (s) => document.querySelector(s);
const state = { account: null };

function getApiBase(){
  // Prefer explicit global, then localStorage override, else same-origin
  if (typeof window !== 'undefined' && window.ATM_API) return window.ATM_API.replace(/\/$/, '');
  const stored = localStorage.getItem('apiBase');
  if (stored && stored !== 'same-origin') return stored.replace(/\/$/, '');
  return '';
}

function setApiBase(base){
  if (!base || base === 'same-origin') localStorage.removeItem('apiBase'); else localStorage.setItem('apiBase', base);
  qs('#apiBaseValue') && (qs('#apiBaseValue').textContent = apiBase() || 'same-origin');
}

const apiBase = (()=>{
  let cache = null;
  return function(){ if (cache === null) cache = getApiBase(); return cache; };
})();

function apiUrl(path){
  const base = apiBase();
  return base ? `${base}${path}` : path;
}

function form(data){
  return Object.entries(data).map(([k,v])=> `${encodeURIComponent(k)}=${encodeURIComponent(v)}`).join('&');
}

async function post(url, data){
  const res = await fetch(apiUrl(url),{method:'POST',headers:{'Content-Type':'application/x-www-form-urlencoded'},body:form(data)});
  const txt = await res.text();
  let json; try{ json = JSON.parse(txt);}catch{ json = {raw:txt}; }
  if(!res.ok) throw json;
  return json;
}

async function get(url){
  const res = await fetch(apiUrl(url));
  const txt = await res.text();
  let json; try{ json = JSON.parse(txt);}catch{ json = {raw:txt}; }
  if(!res.ok) throw json;
  return json;
}

function showApp(){
  qs('#loginPanel').classList.add('hidden');
  qs('#appPanel').classList.remove('hidden');
  qs('#who').textContent = state.account;
  refreshBalance();
}

function showLogin(){
  qs('#appPanel').classList.add('hidden');
  qs('#loginPanel').classList.remove('hidden');
  qs('#loginMsg').textContent = '';
  state.account = null;
}

async function refreshBalance(){
  if(!state.account) return;
  try{
    const r = await get(`/api/balance?accountNumber=${encodeURIComponent(state.account)}`);
    qs('#balance').textContent = `₹ ${Number(r.balance).toFixed(2)}`;
  }catch(e){
    qs('#opMsg').textContent = 'Failed to fetch balance';
  }
}

window.addEventListener('DOMContentLoaded', () => {
  // Show current API base in UI if present
  const baseEl = qs('#apiBaseValue');
  if (baseEl) baseEl.textContent = apiBase() || 'same-origin';
  const saveBaseBtn = qs('#saveApiBase');
  if (saveBaseBtn) {
    saveBaseBtn.addEventListener('click', () => {
      const v = qs('#apiBaseInput').value.trim();
      setApiBase(v);
      // reset cache
      localStorage.getItem('apiBase');
      qs('#opMsg').textContent = 'API base saved';
    });
  }
  qs('#loginBtn').addEventListener('click', async () => {
    const accountNumber = qs('#accountNumber').value.trim();
    const pin = qs('#pin').value.trim();
    try{
      const r = await post('/api/login', {accountNumber, pin});
      state.account = r.accountNumber;
      showApp();
    }catch(e){
      qs('#loginMsg').textContent = e.message || 'Login failed';
    }
  });

  qs('#logoutBtn').addEventListener('click', () => {
    showLogin();
  });

  qs('#refreshBtn').addEventListener('click', refreshBalance);

  qs('#depBtn').addEventListener('click', async () => {
    const amount = Number(qs('#depAmount').value);
    try{
      await post('/api/deposit', {accountNumber: state.account, amount});
      qs('#opMsg').textContent = 'Deposited successfully';
      refreshBalance();
    }catch(e){
      qs('#opMsg').textContent = 'Deposit failed';
    }
  });

  qs('#wdBtn').addEventListener('click', async () => {
    const amount = Number(qs('#wdAmount').value);
    try{
      await post('/api/withdraw', {accountNumber: state.account, amount});
      qs('#opMsg').textContent = 'Withdrawn successfully';
      refreshBalance();
    }catch(e){
      qs('#opMsg').textContent = 'Withdraw failed';
    }
  });

  qs('#tfBtn').addEventListener('click', async () => {
    const toAccount = qs('#toAccount').value.trim();
    const amount = Number(qs('#tfAmount').value);
    try{
      await post('/api/transfer', {fromAccount: state.account, toAccount, amount});
      qs('#opMsg').textContent = 'Transfer successful';
      refreshBalance();
    }catch(e){
      qs('#opMsg').textContent = 'Transfer failed';
    }
  });

  qs('#pinBtn').addEventListener('click', async () => {
    const oldPin = qs('#oldPin').value.trim();
    const newPin = qs('#newPin').value.trim();
    try{
      await post('/api/changePin', {accountNumber: state.account, oldPin, newPin});
      qs('#opMsg').textContent = 'PIN changed';
    }catch(e){
      qs('#opMsg').textContent = 'Change PIN failed';
    }
  });
});


