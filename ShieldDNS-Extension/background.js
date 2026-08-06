// ShieldDNS background service worker
// Works fully standalone — no companion app needed.
// Downloads real ad-block filter lists and applies them via declarativeNetRequest.

// ── Constants ────────────────────────────────────────────────────────────────
const MAX_BLOCK_RULES  = 27000;  // leave room for allow + user rules
const USER_RULE_OFFSET = 29000;  // user custom rules start here

// ── Filter lists (same sources uBlock Origin uses) ───────────────────────────
const DEFAULT_LISTS = [
  {
    id: 'easylist',
    name: 'EasyList',
    url: 'https://easylist.to/easylist/easylist.txt',
    enabled: true,
  },
  {
    id: 'easyprivacy',
    name: 'EasyPrivacy',
    url: 'https://easylist.to/easylist/easyprivacy.txt',
    enabled: true,
  },
  {
    id: 'ublock_filters',
    name: 'uBlock Filters',
    url: 'https://raw.githubusercontent.com/uBlockOrigin/uAssets/master/filters/filters.txt',
    enabled: true,
  },
  {
    id: 'adguard_popup',
    name: 'AdGuard Popups',
    url: 'https://filters.adtidy.org/extension/ublock/filters/19.txt',
    enabled: true,
  },
  {
    id: 'oisd_small',
    name: 'OISD Small',
    url: 'https://small.oisd.nl/domainswild2',
    enabled: true,
  },
];

// ── Domains that must NEVER be blocked ───────────────────────────────────────
const ALWAYS_ALLOW = new Set([
  'googleapis.com', 'gstatic.com', 'google.com', 'googleusercontent.com',
  'googlevideo.com', 'youtube.com', 'ytimg.com', 'ggpht.com',
  'microsoft.com', 'office.com', 'outlook.com', 'live.com', 'windows.net',
  'azure.com', 'microsoftonline.com',
  'apple.com', 'icloud.com',
  'mozilla.org', 'firefox.com',
  'github.com', 'githubusercontent.com', 'githubassets.com',
  'cloudflare.com', 'cloudflare-dns.com',
  'anthropic.com', 'claude.ai',
  'paypal.com', 'stripe.com',
  'amazon.com', 'netflix.com', 'spotify.com',
  'wikipedia.org', 'wikimedia.org',
  'stackoverflow.com', 'stackexchange.com',
  'jsdelivr.net', 'unpkg.com', 'fastly.net', 'akamaized.net',
  'fontawesome.com', 'bootstrapcdn.com', 'jquery.com',
  'twitter.com', 'x.com', 'facebook.com', 'instagram.com',
  'reddit.com', 'imgur.com', 'twitch.tv', 'vimeo.com',
]);

// ── Domain helpers ────────────────────────────────────────────────────────────
function getBase(host) {
  const p = host.split('.');
  return p.length >= 2 ? p.slice(-2).join('.') : host;
}

function isBlockedByAllow(domain) {
  return ALWAYS_ALLOW.has(domain) || ALWAYS_ALLOW.has(getBase(domain));
}

function isValidDomain(d) {
  return typeof d === 'string' &&
    d.length >= 3 && d.length <= 253 &&
    d.includes('.') && !d.includes(' ') && !d.includes('/') &&
    !d.startsWith('.') && !d.startsWith('localhost') &&
    /^[a-z0-9._*-]+$/i.test(d);
}

// ── Filter list parser ────────────────────────────────────────────────────────
// Handles: uBlock/AdGuard (||domain^), hosts (0.0.0.0 domain), plain domains,
//          element hiding (##selector), per-site hiding (site.com##selector)
function parseList(text) {
  const blockDomains  = new Set();
  const allowDomains  = new Set();
  const globalSelectors = new Set();
  const siteSelectors   = {};  // { 'example.com': Set<selector> }

  for (const raw of text.split('\n')) {
    const line = raw.trim();
    if (!line || line[0] === '!' || line[0] === '[') continue;

    // ── Exception rule: @@||domain^ ──────────────────────────────────────────
    if (line.startsWith('@@||')) {
      const d = extractRuleDomain(line.slice(4));
      if (d) allowDomains.add(d);
      continue;
    }

    // ── Network block: ||domain^ ─────────────────────────────────────────────
    if (line.startsWith('||')) {
      const d = extractRuleDomain(line.slice(2));
      if (d && !isBlockedByAllow(d)) blockDomains.add(d);
      continue;
    }

    // ── Skip other network syntax ─────────────────────────────────────────────
    if (line[0] === '|' || line[0] === '@') continue;

    // ── Element hiding: ##selector or site.com##selector ─────────────────────
    const hhIdx = line.indexOf('##');
    if (hhIdx >= 0 && !line.includes('#@#')) {
      const sitePart = hhIdx > 0 ? line.slice(0, hhIdx) : '';
      const selector = line.slice(hhIdx + 2).trim();

      // Skip scriptlets and extended CSS
      if (!selector || selector.startsWith('+js(') || selector.startsWith('script:') ||
          selector.startsWith(':xpath(') || selector.startsWith(':has-text(')) continue;

      if (!sitePart || sitePart === '*') {
        globalSelectors.add(selector);
      } else {
        for (let site of sitePart.split(',')) {
          site = site.trim().replace(/^www\./, '');
          if (!site || site.startsWith('~') || !site.includes('.')) continue;
          if (!siteSelectors[site]) siteSelectors[site] = new Set();
          siteSelectors[site].add(selector);
        }
      }
      continue;
    }

    // ── Hosts format: 0.0.0.0 domain.com ─────────────────────────────────────
    if (line.startsWith('0.0.0.0 ') || line.startsWith('127.0.0.1 ')) {
      const parts = line.split(/\s+/);
      const d = parts[1]?.split('#')[0].trim();
      if (d && isValidDomain(d) && !isBlockedByAllow(d)) blockDomains.add(d);
      continue;
    }

    // ── Skip CSS element hiding rules (#...) ──────────────────────────────────
    if (line[0] === '#') continue;

    // ── Plain domain ──────────────────────────────────────────────────────────
    const d = line.split('#')[0].trim();
    if (isValidDomain(d) && !isBlockedByAllow(d)) blockDomains.add(d);
  }

  return { blockDomains, allowDomains, globalSelectors, siteSelectors };
}

function extractRuleDomain(s) {
  // Strip options and anchors: domain.com^$popup → domain.com
  const end = s.search(/[\^$@/\s]/);
  const d = (end >= 0 ? s.slice(0, end) : s).trim().replace(/^\*\./, '');
  return isValidDomain(d) ? d.toLowerCase() : null;
}

// ── Build declarativeNetRequest rules ────────────────────────────────────────
function buildRules(blockDomains, allowDomains) {
  const rules = [];
  let id = 1;

  // Allow rules — priority 5 always beats block priority 1
  for (const d of ALWAYS_ALLOW) {
    rules.push(makeRule(id++, 5, 'allow', `||${d}^`));
  }
  for (const d of allowDomains) {
    if (id > ALWAYS_ALLOW.size + 1000) break;
    rules.push(makeRule(id++, 5, 'allow', `||${d}^`));
  }

  // Block rules
  let count = 0;
  for (const d of blockDomains) {
    if (count >= MAX_BLOCK_RULES) break;
    if (allowDomains.has(d) || isBlockedByAllow(d)) continue;
    rules.push(makeRule(id++, 1, 'block', `||${d}^`));
    count++;
  }

  return rules;
}

function makeRule(id, priority, type, urlFilter) {
  return {
    id,
    priority,
    action: { type },
    condition: { urlFilter, isUrlFilterCaseSensitive: false },
  };
}

// ── CSS builder ───────────────────────────────────────────────────────────────
function buildCSS(selectors) {
  if (!selectors?.size) return '';
  // Batch selectors into groups of 500 to avoid overly long selector strings
  const arr = [...selectors];
  const chunks = [];
  for (let i = 0; i < arr.length; i += 500) {
    chunks.push(arr.slice(i, i + 500).join(',\n') + ' { display:none!important; visibility:hidden!important; }');
  }
  return chunks.join('\n');
}

// ── Apply rules to declarativeNetRequest in batches ───────────────────────────
async function applyNetworkRules(rules) {
  const existing = await chrome.declarativeNetRequest.getDynamicRules();
  await chrome.declarativeNetRequest.updateDynamicRules({
    removeRuleIds: existing.map(r => r.id),
  });

  const BATCH = 5000;
  for (let i = 0; i < rules.length; i += BATCH) {
    await chrome.declarativeNetRequest.updateDynamicRules({
      addRules: rules.slice(i, i + BATCH),
    });
  }
}

// ── Main update function ──────────────────────────────────────────────────────
async function updateAllLists() {
  const { filterLists } = await chrome.storage.local.get('filterLists');
  const lists = (filterLists ?? DEFAULT_LISTS).filter(l => l.enabled);

  await chrome.storage.local.set({ status: 'Updating filter lists…', updating: true });

  const allBlock      = new Set();
  const allAllow      = new Set();
  const allGlobal     = new Set();
  const allSite       = {};

  for (const list of lists) {
    try {
      await chrome.storage.local.set({ status: `Downloading ${list.name}…` });
      const resp = await fetch(list.url, { cache: 'reload' });
      if (!resp.ok) throw new Error(`HTTP ${resp.status}`);
      const text = await resp.text();

      const parsed = parseList(text);
      for (const d of parsed.blockDomains)    allBlock.add(d);
      for (const d of parsed.allowDomains)    allAllow.add(d);
      for (const s of parsed.globalSelectors) allGlobal.add(s);
      for (const [site, sels] of Object.entries(parsed.siteSelectors)) {
        if (!allSite[site]) allSite[site] = new Set();
        for (const s of sels) allSite[site].add(s);
      }
    } catch (e) {
      console.error(`[ShieldDNS] ${list.name} failed:`, e.message);
    }
  }

  // Build and apply network rules
  await chrome.storage.local.set({ status: 'Applying network rules…' });
  const rules = buildRules(allBlock, allAllow);
  await applyNetworkRules(rules);

  const blockCount = rules.filter(r => r.action.type === 'block').length;

  // Build cosmetic CSS
  const globalCSS = buildCSS(allGlobal);
  const siteCSS = {};
  for (const [site, sels] of Object.entries(allSite)) {
    const css = buildCSS(sels);
    if (css) siteCSS[site] = css;
  }

  await chrome.storage.local.set({
    globalCSS,
    siteCSS,
    blockRuleCount: blockCount,
    lastUpdate: Date.now(),
    updating: false,
    status: `Blocking ${blockCount.toLocaleString()} domains`,
  });

  updateBadge();
  console.log(`[ShieldDNS] Done — ${blockCount} block rules, ${allGlobal.size} CSS selectors`);
}

// ── User custom rules ─────────────────────────────────────────────────────────
async function addUserRule(domain) {
  const { userRules = [] } = await chrome.storage.local.get('userRules');
  if (userRules.includes(domain)) return;
  userRules.push(domain);
  await chrome.storage.local.set({ userRules });
  await applyUserRules(userRules);
}

async function removeUserRule(domain) {
  const { userRules = [] } = await chrome.storage.local.get('userRules');
  const filtered = userRules.filter(d => d !== domain);
  await chrome.storage.local.set({ userRules: filtered });
  await applyUserRules(filtered);
}

async function applyUserRules(domains) {
  // Remove existing user rules
  const existing = await chrome.declarativeNetRequest.getDynamicRules();
  const userIds  = existing.filter(r => r.id >= USER_RULE_OFFSET).map(r => r.id);
  const newRules = domains.map((d, i) => makeRule(USER_RULE_OFFSET + i, 2, 'block', `||${d}^`));
  await chrome.declarativeNetRequest.updateDynamicRules({
    removeRuleIds: userIds,
    addRules: newRules,
  });
}

// ── Badge ─────────────────────────────────────────────────────────────────────
let hiddenCount = 0;

function updateBadge() {
  chrome.storage.local.get(['blockRuleCount', 'enabled']).then(({ blockRuleCount, enabled }) => {
    if (enabled === false) {
      chrome.action.setBadgeText({ text: 'OFF' });
      chrome.action.setBadgeBackgroundColor({ color: '#7B8CB0' });
    } else {
      const k = blockRuleCount >= 1000 ? `${Math.round(blockRuleCount / 1000)}K` : String(blockRuleCount ?? '');
      chrome.action.setBadgeText({ text: k });
      chrome.action.setBadgeBackgroundColor({ color: '#00D98B' });
    }
  });
}

// ── Global enable/disable ─────────────────────────────────────────────────────
async function setEnabled(val) {
  await chrome.storage.local.set({ enabled: val });
  if (!val) {
    // Remove all block rules (keep allow rules)
    const existing = await chrome.declarativeNetRequest.getDynamicRules();
    await chrome.declarativeNetRequest.updateDynamicRules({
      removeRuleIds: existing.filter(r => r.action.type === 'block').map(r => r.id),
    });
    chrome.action.setBadgeText({ text: 'OFF' });
    chrome.action.setBadgeBackgroundColor({ color: '#7B8CB0' });
  } else {
    await updateAllLists();
    updateBadge();
  }
}

// ── Pause per site ────────────────────────────────────────────────────────────
async function toggleSite(hostname) {
  const { paused = [] } = await chrome.storage.local.get('paused');
  const idx = paused.indexOf(hostname);
  if (idx >= 0) paused.splice(idx, 1);
  else paused.push(hostname);
  await chrome.storage.local.set({ paused });
  return paused.includes(hostname);
}

// ── Message handler ───────────────────────────────────────────────────────────
chrome.runtime.onMessage.addListener((msg, sender, reply) => {
  switch (msg.type) {

    case 'GET_STATS':
      chrome.storage.local.get(['blockRuleCount','lastUpdate','status','updating','enabled','userRules']).then(d => {
        reply({
          blockRuleCount: d.blockRuleCount ?? 0,
          hiddenCount,
          lastUpdate:     d.lastUpdate ?? 0,
          status:         d.status ?? 'Loading…',
          updating:       d.updating ?? false,
          enabled:        d.enabled !== false,
          userRules:      d.userRules ?? [],
        });
      });
      return true;

    case 'GET_LISTS':
      chrome.storage.local.get('filterLists').then(d => {
        reply({ lists: d.filterLists ?? DEFAULT_LISTS });
      });
      return true;

    case 'SET_LISTS':
      chrome.storage.local.set({ filterLists: msg.lists }).then(() => {
        updateAllLists();
        reply({ ok: true });
      });
      return true;

    case 'UPDATE_NOW':
      updateAllLists().then(() => reply({ ok: true }));
      return true;

    case 'SET_ENABLED':
      setEnabled(msg.value).then(() => reply({ ok: true }));
      return true;

    case 'ADD_USER_RULE':
      addUserRule(msg.domain).then(() => reply({ ok: true }));
      return true;

    case 'REMOVE_USER_RULE':
      removeUserRule(msg.domain).then(() => reply({ ok: true }));
      return true;

    case 'GET_COSMETIC': {
      const host = msg.hostname || '';
      const base  = getBase(host);
      chrome.storage.local.get(['globalCSS', 'siteCSS', 'paused', 'enabled']).then(d => {
        const paused  = d.paused ?? [];
        const enabled = d.enabled !== false;
        const isPaused = paused.includes(host) || paused.includes(base);
        if (!enabled || isPaused) { reply({ css: '' }); return; }
        const siteCss = (d.siteCSS?.[host] || '') + '\n' + (d.siteCSS?.[base] || '');
        reply({ css: (d.globalCSS || '') + '\n' + siteCss });
      });
      return true;
    }

    case 'GET_SITE_STATE': {
      const host = msg.hostname || '';
      chrome.storage.local.get(['paused', 'enabled']).then(d => {
        const paused = d.paused ?? [];
        reply({
          enabled: d.enabled !== false,
          paused:  paused.includes(host) || paused.includes(getBase(host)),
        });
      });
      return true;
    }

    case 'TOGGLE_SITE':
      toggleSite(msg.hostname).then(isPaused => reply({ paused: isPaused }));
      return true;

    case 'ELEMENT_HIDDEN':
      hiddenCount++;
      break;

    case 'REPORT_LINKS':
      // Content script reports all external domains linked from the page.
      // Stored per-tab so shouldBlockRedirect can check if a new tab
      // destination was actually a visible link (user intent) or script-opened (ad).
      if (sender.tab?.id) {
        chrome.storage.session.get('tabLinks').then(d => {
          const links = d.tabLinks ?? {};
          links[sender.tab.id] = msg.domains ?? [];
          chrome.storage.session.set({ tabLinks: links });
        });
      }
      break;
  }
});

// ── Tab redirect blocker (popup tabs) ────────────────────────────────────────
const TRUSTED_TAB = new Set([...ALWAYS_ALLOW,
  'twitch.tv','vimeo.com','dailymotion.com','twitter.com','x.com',
  'facebook.com','instagram.com','reddit.com','imgur.com',
]);
const AD_PREFIXES  = new Set(['ad','ads','adx','pop','popunder','popup','px','mx','wk','clk','lnk','trk','s1','s2','s3','go','srv']);
const BLOCK_PARAMS = /[?&](affid|aff_id|clickid|click_id|adid|affiliate|redir|redirect|goto|land)=/i;
const BLOCK_PATH   = /\/(click|popup|popunder|redir|redirect|track|clk|banner)\//i;
// utm_medium=display/banner/cpc = explicit ad campaign markers (e.g. noon.com?utm_medium=display)
const BLOCK_UTM    = /[?&]utm_medium=(display|banner|cpc|interstitial|popup|paid|ad|ads)/i;

function tabHost(url) {
  try { return new URL(url).hostname.toLowerCase(); } catch { return null; }
}

// Async version: checks whether the destination was a visible link on the opener page.
// If content.js has reported page links and the destination is NOT among them,
// the tab was opened by a script (ad), not a user click on a real link.
async function shouldBlockRedirect(sourceTabId, openerUrl, newUrl) {
  if (!newUrl || !openerUrl) return false;
  if (/^(chrome|about|data):/.test(newUrl)) return false;

  const oh = tabHost(openerUrl), nh = tabHost(newUrl);
  if (!oh || !nh) return false;

  // Same registrable domain → always allow (Next/Prev, player iframes, etc.)
  if (getBase(oh) === getBase(nh)) return false;

  // Trusted domain → always allow
  if (TRUSTED_TAB.has(nh) || TRUSTED_TAB.has(getBase(nh))) return false;

  // Explicit ad URL signals → block immediately
  if (BLOCK_PARAMS.test(newUrl) || BLOCK_PATH.test(newUrl) || BLOCK_UTM.test(newUrl)) return true;

  // Short known ad subdomain prefix → block
  const parts = nh.split('.');
  if (parts.length >= 3 && parts[0].length <= 4 && AD_PREFIXES.has(parts[0])) return true;

  // ── Smart link check ────────────────────────────────────────────────────────
  // content.js scans <a href> tags and reports external domains to us.
  // If the destination domain was NOT a visible link on the opener page,
  // it was opened programmatically (ad redirect) → block it.
  const { tabLinks = {} } = await chrome.storage.session.get('tabLinks');
  const pageLinks = tabLinks[sourceTabId];

  if (pageLinks && pageLinks.length > 0) {
    const linkSet = new Set(pageLinks);
    const nhBase  = getBase(nh);
    // Destination not in any visible link on the page → script-triggered → block
    if (!linkSet.has(nh) && !linkSet.has(nhBase)) return true;
    // Destination IS a visible link → user likely clicked it → allow
    return false;
  }

  // No link data yet (page just opened) → conservative: allow
  return false;
}

chrome.webNavigation.onCreatedNavigationTarget.addListener(async ({ sourceTabId, tabId, url }) => {
  const { enabled = true } = await chrome.storage.local.get('enabled');
  if (!enabled || !sourceTabId || sourceTabId < 0) return;
  let opener;
  try { opener = await chrome.tabs.get(sourceTabId); } catch { return; }
  if (!opener?.url || /^chrome:/.test(opener.url)) return;

  if (await shouldBlockRedirect(sourceTabId, opener.url, url)) {
    chrome.tabs.remove(tabId, () => {});
  } else if (!url || url === 'about:blank') {
    chrome.storage.session.get('pending').then(d => {
      const p = d.pending ?? {};
      p[tabId] = { openerUrl: opener.url, sourceTabId, ts: Date.now() };
      chrome.storage.session.set({ pending: p });
    });
  }
});

chrome.tabs.onUpdated.addListener(async (tabId, changeInfo) => {
  const url = changeInfo.url;
  if (!url || url === 'about:blank') return;
  const d = await chrome.storage.session.get('pending');
  const p = d.pending ?? {};
  const entry = p[tabId];
  if (!entry) return;
  delete p[tabId];
  await chrome.storage.session.set({ pending: p });
  if (await shouldBlockRedirect(entry.sourceTabId ?? -1, entry.openerUrl, url)) {
    chrome.tabs.remove(tabId, () => {});
  }
});

chrome.tabs.onRemoved.addListener((tabId) => {
  // Clean up pending and tabLinks for closed tab
  chrome.storage.session.get(['pending','tabLinks']).then(d => {
    const p = d.pending ?? {};
    const l = d.tabLinks ?? {};
    let changed = false;
    if (p[tabId]) { delete p[tabId]; changed = true; }
    if (l[tabId]) { delete l[tabId]; changed = true; }
    if (changed) chrome.storage.session.set({ pending: p, tabLinks: l });
  });
});

// ── Alarms ────────────────────────────────────────────────────────────────────
chrome.alarms.onAlarm.addListener(({ name }) => {
  if (name === 'updateLists') updateAllLists();
});

// ── Init ──────────────────────────────────────────────────────────────────────
chrome.runtime.onInstalled.addListener(() => {
  chrome.alarms.create('updateLists', { periodInMinutes: 1440 }); // daily
  updateAllLists();
});

chrome.runtime.onStartup.addListener(updateBadge);
