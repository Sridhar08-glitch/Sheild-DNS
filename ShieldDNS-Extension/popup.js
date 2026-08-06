// popup.js — ShieldDNS v2 popup controller

const $ = id => document.getElementById(id);
const globalToggle = $('globalToggle');
const statusDot    = $('statusDot');
const statusText   = $('statusText');
const statRules    = $('statRules');
const statHidden   = $('statHidden');
const statLast     = $('statLast');
const siteName     = $('siteName');
const siteToggle   = $('siteToggle');
const listItems    = $('listItems');
const domainInput  = $('domainInput');
const addBtn       = $('addBtn');
const domainList   = $('domainList');
const updateBtn    = $('updateBtn');

let currentHost  = '';
let siteIsPaused = false;
let isEnabled    = true;

// ── Get active tab hostname ───────────────────────────────────────────────────
chrome.tabs.query({ active: true, currentWindow: true }, ([tab]) => {
  if (!tab?.url) return;
  try {
    currentHost = new URL(tab.url).hostname.replace(/^www\./, '');
    siteName.textContent = currentHost || '—';
  } catch {}
  loadSiteState();
});

function loadSiteState() {
  chrome.runtime.sendMessage({ type: 'GET_SITE_STATE', hostname: currentHost }, res => {
    if (!res) return;
    isEnabled    = res.enabled;
    siteIsPaused = res.paused;
    renderGlobalToggle();
    renderSiteToggle();
  });
}

// ── Stats ─────────────────────────────────────────────────────────────────────
chrome.runtime.sendMessage({ type: 'GET_STATS' }, res => {
  if (!res) return;
  statRules.textContent  = res.blockRuleCount >= 1000
    ? `${(res.blockRuleCount / 1000).toFixed(0)}K` : res.blockRuleCount;
  statHidden.textContent = res.hiddenCount ?? 0;
  statLast.textContent   = res.lastUpdate
    ? timeAgo(res.lastUpdate) : '—';

  isEnabled = res.enabled !== false;
  renderGlobalToggle();

  statusDot.className   = 'status-dot' + (res.updating ? ' loading' : '');
  statusText.textContent = res.status ?? 'Ready';
  updateBtn.disabled    = !!res.updating;
});

function timeAgo(ts) {
  const m = Math.floor((Date.now() - ts) / 60000);
  if (m < 1)    return 'just now';
  if (m < 60)   return `${m}m ago`;
  if (m < 1440) return `${Math.floor(m / 60)}h ago`;
  return `${Math.floor(m / 1440)}d ago`;
}

// ── Global toggle ─────────────────────────────────────────────────────────────
globalToggle.addEventListener('click', () => {
  isEnabled = !isEnabled;
  renderGlobalToggle();
  chrome.runtime.sendMessage({ type: 'SET_ENABLED', value: isEnabled });
});

function renderGlobalToggle() {
  globalToggle.classList.toggle('on', isEnabled);
}

// ── Site toggle ───────────────────────────────────────────────────────────────
siteToggle.addEventListener('click', () => {
  if (!currentHost) return;
  chrome.runtime.sendMessage({ type: 'TOGGLE_SITE', hostname: currentHost }, res => {
    siteIsPaused = res?.paused ?? !siteIsPaused;
    renderSiteToggle();
  });
});

function renderSiteToggle() {
  if (siteIsPaused) {
    siteToggle.textContent = 'Paused on site';
    siteToggle.className   = 'site-badge paused';
  } else {
    siteToggle.textContent = 'Active on site';
    siteToggle.className   = 'site-badge active';
  }
}

// ── Filter lists panel ────────────────────────────────────────────────────────
chrome.runtime.sendMessage({ type: 'GET_LISTS' }, res => {
  if (!res?.lists) return;
  renderLists(res.lists);
});

function renderLists(lists) {
  listItems.innerHTML = '';
  lists.forEach(list => {
    const row = document.createElement('div');
    row.className = 'list-item';
    row.innerHTML = `
      <input type="checkbox" class="list-check" data-id="${esc(list.id)}" ${list.enabled ? 'checked' : ''}>
      <span class="list-name">${esc(list.name)}</span>
    `;
    row.querySelector('.list-check').addEventListener('change', e => {
      list.enabled = e.target.checked;
      chrome.runtime.sendMessage({ type: 'SET_LISTS', lists });
    });
    listItems.appendChild(row);
  });
}

// ── Update now ────────────────────────────────────────────────────────────────
updateBtn.addEventListener('click', () => {
  updateBtn.disabled     = true;
  updateBtn.textContent  = 'Updating…';
  statusDot.className    = 'status-dot loading';
  statusText.textContent = 'Updating…';
  chrome.runtime.sendMessage({ type: 'UPDATE_NOW' }, () => {
    updateBtn.textContent = 'Update lists';
    setTimeout(() => location.reload(), 500);
  });
});

// ── Tabs ──────────────────────────────────────────────────────────────────────
document.querySelectorAll('.tab').forEach(tab => {
  tab.addEventListener('click', () => {
    document.querySelectorAll('.tab,.panel').forEach(el => el.classList.remove('active'));
    tab.classList.add('active');
    document.getElementById(`panel-${tab.dataset.tab}`).classList.add('active');
  });
});

// ── Custom domain block ───────────────────────────────────────────────────────
chrome.runtime.sendMessage({ type: 'GET_STATS' }, res => {
  if (res?.userRules) renderDomainList(res.userRules);
});

addBtn.addEventListener('click', addDomain);
domainInput.addEventListener('keydown', e => { if (e.key === 'Enter') addDomain(); });

function addDomain() {
  const val = domainInput.value.trim().toLowerCase()
    .replace(/^https?:\/\//, '').replace(/\/.*$/, '');
  if (!val || !val.includes('.')) return;
  chrome.runtime.sendMessage({ type: 'ADD_USER_RULE', domain: val }, () => {
    chrome.runtime.sendMessage({ type: 'GET_STATS' }, res => {
      if (res?.userRules) renderDomainList(res.userRules);
    });
    domainInput.value = '';
  });
}

function removeDomain(domain) {
  chrome.runtime.sendMessage({ type: 'REMOVE_USER_RULE', domain }, () => {
    chrome.runtime.sendMessage({ type: 'GET_STATS' }, res => {
      if (res?.userRules) renderDomainList(res.userRules);
    });
  });
}

function renderDomainList(list) {
  domainList.innerHTML = '';
  (list || []).forEach(d => {
    const item = document.createElement('div');
    item.className = 'domain-item';
    item.innerHTML = `<span>${esc(d)}</span><button class="domain-rm">&#x2715;</button>`;
    item.querySelector('.domain-rm').addEventListener('click', () => removeDomain(d));
    domainList.appendChild(item);
  });
}

function esc(s) {
  return String(s).replace(/&/g,'&amp;').replace(/</g,'&lt;').replace(/>/g,'&gt;');
}
