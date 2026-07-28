const API = "/api/v1";
let token = localStorage.getItem("ledger_token") || "";
let me = null;
const $ = (id) => document.getElementById(id);
const views = ["loginView", "dashboardView", "accountsView", "txnsView", "reconView"];

function show(view) {
  views.forEach((v) => $(v).classList.toggle("hidden", v !== view));
  $("nav").classList.toggle("hidden", view === "loginView");
  document.querySelectorAll("#nav button[data-view]").forEach((b) => {
    b.classList.toggle("active", b.dataset.view === view.replace("View", ""));
  });
}

async function api(path, opts = {}) {
  const headers = { ...(opts.headers || {}) };
  if (token) headers.Authorization = `Bearer ${token}`;
  if (opts.body && !(opts.body instanceof URLSearchParams) && typeof opts.body !== "string") {
    headers["Content-Type"] = "application/json";
    opts.body = JSON.stringify(opts.body);
  }
  const res = await fetch(`${API}${path}`, { ...opts, headers });
  if (!res.ok) {
    const err = await res.json().catch(() => ({ message: res.statusText }));
    throw new Error(err.message || err.code || "Request failed");
  }
  return res.json();
}

async function loadDashboard() {
  const t = await api("/dashboard/transaction-summary");
  const r = await api("/dashboard/reconciliation-summary");
  $("userChip").textContent = `${me.full_name} · ${me.role}`;
  $("stats").innerHTML = [
    ["Transactions", t.totalTransactions],
    ["Successful", t.successful],
    ["Volume", `$${t.volume}`],
    ["Open exceptions", r.openExceptions],
    ["Amt under review", `$${r.amountUnderInvestigation}`],
    ["Accounts", r.accountsTracked],
  ]
    .map(([k, v]) => `<div class="stat"><span>${k}</span><b>${v}</b></div>`)
    .join("");
}

async function loadAccounts() {
  const rows = await api("/accounts");
  $("accountList").innerHTML = rows
    .map(
      (a) => `<div class="row"><div><strong>${a.accountId}</strong><div class="meta">${a.accountType} · ${a.accountNumberMasked} · ${a.status}</div></div>
      <div>$${a.availableBalance || "0"}</div></div>`
    )
    .join("");
}

async function loadTxns() {
  const rows = await api("/transactions");
  $("txnList").innerHTML = rows
    .map(
      (t) => `<div class="row" data-id="${t.transactionId}">
      <div><strong>${t.transactionId}</strong><div class="meta">${t.transactionType} · ${t.sourceAccountId || ""} → ${t.destinationAccountId || ""} · ${t.reference || ""}</div></div>
      <div><span class="badge">${t.status}</span> $${t.amount}</div></div>`
    )
    .join("");
  $("txnList").querySelectorAll(".row").forEach((el) =>
    el.addEventListener("click", () => openTxn(el.dataset.id))
  );
}

async function openTxn(id) {
  const t = await api(`/transactions/${id}`);
  $("txnDetail").classList.remove("hidden");
  const entries = (t.journal?.entries || [])
    .map((e) => `<li>${e.direction} ${e.accountId} $${e.amount}</li>`)
    .join("");
  $("txnDetail").innerHTML = `
    <h3>${t.transactionId}</h3>
    <p class="meta">${t.status} · journal ${t.journalId || "—"}</p>
    <p>$${t.amount} ${t.currency} · ${t.reference || ""}</p>
    <ul>${entries}</ul>
    <div class="actions"><button id="revBtn" type="button">Request reversal</button></div>`;
  $("revBtn")?.addEventListener("click", async () => {
    await api(`/transactions/${id}/reversal-requests`, {
      method: "POST",
      headers: { "Idempotency-Key": crypto.randomUUID() },
    });
    alert("Reversal posted (linked opposite journal)");
    loadTxns();
    openTxn(id);
  });
}

$("transferBtn").addEventListener("click", async () => {
  await api("/transactions/transfers", {
    method: "POST",
    headers: { "Idempotency-Key": crypto.randomUUID() },
    body: {
      sourceAccountId: "ACC-1001",
      destinationAccountId: "ACC-2008",
      amount: "50.00",
      currency: "USD",
      reference: "UI transfer",
    },
  });
  loadTxns();
  loadDashboard();
});

$("runReconBtn").addEventListener("click", async () => {
  const out = await api("/reconciliation/runs", { method: "POST" });
  $("reconOut").textContent = JSON.stringify(out, null, 2);
  const ex = await api("/reconciliation/exceptions");
  $("excList").innerHTML = ex
    .map(
      (e) => `<div class="row"><div><strong>${e.exceptionId}</strong><div class="meta">${e.exceptionType} · ${e.transactionId}</div></div>
      <div>${e.status} Δ$${e.difference}</div></div>`
    )
    .join("");
});

$("loginForm").addEventListener("submit", async (e) => {
  e.preventDefault();
  const fd = new FormData(e.target);
  const body = new URLSearchParams({ username: fd.get("email"), password: fd.get("password") });
  const res = await fetch(`${API}/auth/login`, { method: "POST", body });
  if (!res.ok) return alert("Login failed");
  const data = await res.json();
  token = data.access_token;
  me = data.user;
  localStorage.setItem("ledger_token", token);
  show("dashboardView");
  loadDashboard();
});

$("logoutBtn").addEventListener("click", () => {
  token = "";
  me = null;
  localStorage.removeItem("ledger_token");
  show("loginView");
});

document.querySelectorAll("#nav button[data-view]").forEach((b) => {
  b.addEventListener("click", () => {
    const view = `${b.dataset.view}View`;
    show(view);
    if (view === "dashboardView") loadDashboard();
    if (view === "accountsView") loadAccounts();
    if (view === "txnsView") loadTxns();
  });
});

(async function boot() {
  if (!token) return show("loginView");
  try {
    me = await api("/auth/me");
    show("dashboardView");
    loadDashboard();
  } catch {
    token = "";
    localStorage.removeItem("ledger_token");
    show("loginView");
  }
})();
