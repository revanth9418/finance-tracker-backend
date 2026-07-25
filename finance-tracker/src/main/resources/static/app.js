const categories = ["FOOD", "TRANSPORT", "ENTERTAINMENT", "HOUSING", "UTILITIES", "HEALTHCARE", "SHOPPING", "EDUCATION", "SAVINGS", "SALARY", "OTHER"];
const types = ["EXPENSE", "INCOME"];
const accountTypes = ["CHECKING", "SAVINGS", "CREDIT_CARD", "CASH", "INVESTMENT"];
const recurrenceFrequencies = ["MONTHLY", "WEEKLY"];
const AUTH_TOKEN_KEY = "financeAuthToken";
let accounts = [];
let expensePie;
let monthlyBar;

function getAuthToken() {
  return localStorage.getItem(AUTH_TOKEN_KEY);
}

function captureTokenFromUrl() {
  const params = new URLSearchParams(window.location.search);
  const token = params.get("token");
  if (!token) {
    return;
  }
  localStorage.setItem(AUTH_TOKEN_KEY, token);
  params.delete("token");
  const query = params.toString();
  const nextUrl = `${window.location.pathname}${query ? `?${query}` : ""}${window.location.hash}`;
  window.history.replaceState({}, "", nextUrl);
}

const money = value => new Intl.NumberFormat("en-US", { style: "currency", currency: "USD" }).format(Number(value || 0));
const today = () => new Date().toISOString().slice(0, 10);
const currentMonth = () => new Date().toISOString().slice(0, 7);
const escapeHtml = value => String(value ?? "").replace(/[&<>"']/g, character => ({
  "&": "&amp;",
  "<": "&lt;",
  ">": "&gt;",
  '"': "&quot;",
  "'": "&#39;"
}[character]));

function monthBounds(month) {
  const [year, monthIndex] = month.split("-").map(Number);
  const endDate = new Date(year, monthIndex, 0).getDate();
  return { start: `${month}-01`, end: `${month}-${String(endDate).padStart(2, "0")}` };
}

async function api(path, options = {}) {
  const headers = { "Content-Type": "application/json", ...(options.headers || {}) };
  const token = getAuthToken();
  if (token) {
    headers.Authorization = `Bearer ${token}`;
  }
  const { headers: _ignoredHeaders, ...fetchOptions } = options;
  const response = await fetch(path, {
    ...fetchOptions,
    headers,
    credentials: "include"
  });
  if (!response.ok) throw new Error(await response.text());
  const contentType = response.headers.get("content-type") || "";
  return contentType.includes("application/json") ? response.json() : response.text();
}

async function startGoogleAuth() {
  window.location.href = "http://localhost:8080/oauth2/authorization/google";
}

async function startGoogleSignup() {
  window.location.href = "http://localhost:8080/oauth2/authorization/google";
}

async function logout() {
  localStorage.removeItem(AUTH_TOKEN_KEY);
  await api("/api/auth/logout", { method: "POST" });
  window.location.reload();
}

function fillSelect(selector, values, emptyLabel) {
  document.querySelectorAll(selector).forEach(select => {
    const current = select.value;
    select.innerHTML = emptyLabel ? `<option value="">${emptyLabel}</option>` : "";
    values.forEach(value => select.insertAdjacentHTML("beforeend", `<option value="${value}">${value.replaceAll("_", " ")}</option>`));
    if (current) select.value = current;
  });
}

function fillAccountSelects() {
  document.querySelectorAll('select[name="accountId"], select[name="fromAccountId"], select[name="toAccountId"]').forEach(select => {
    const current = select.value;
    const required = select.hasAttribute("required");
    select.innerHTML = required ? "" : '<option value="">No account</option>';
    accounts.forEach(account => select.insertAdjacentHTML("beforeend", `<option value="${account.id}">${escapeHtml(account.name)}</option>`));
    if (current) select.value = current;
  });
}

function formData(form) {
  const data = Object.fromEntries(new FormData(form).entries());
  form.querySelectorAll('input[type="checkbox"]').forEach(input => data[input.name] = input.checked);
  Object.keys(data).forEach(key => data[key] === "" && delete data[key]);
  return data;
}

function bindForm(id, path, afterSubmit) {
  document.getElementById(id).addEventListener("submit", async event => {
    event.preventDefault();
    const form = event.currentTarget;
    const data = formData(form);
    const method = data.id ? "PUT" : "POST";
    const url = data.id ? `${path}/${data.id}` : path;
    delete data.id;
    await api(url, { method, body: JSON.stringify(data) });
    form.reset();
    setDefaults();
    await afterSubmit();
  });
}

async function loadDashboard() {
  const month = document.getElementById("activeMonth").value;
  const data = await api(`/api/dashboard?month=${month}`);
  document.getElementById("income").textContent = money(data.monthlyIncome);
  document.getElementById("expenses").textContent = money(data.monthlyExpenses);
  document.getElementById("balance").textContent = money(data.totalBalance);
  document.getElementById("remainingBudget").textContent = money(data.remainingBudget);
  document.getElementById("alerts").innerHTML = data.alerts.map(alert => `<div class="alert">${escapeHtml(alert)}</div>`).join("");
  renderBudgetComparison(data.budgetComparisons);
  renderCharts(data.expensesByCategory, data.incomeVsExpenses);
}

function renderBudgetComparison(items) {
  document.getElementById("budgetComparison").innerHTML = items.map(item => `
    <div class="item">
      <div class="item-row">
        <strong>${escapeHtml(item.category)}</strong>
        <span class="${item.status.toLowerCase()}">${item.percentUsed}% used</span>
      </div>
      <div class="progress"><span style="width:${Math.min(item.percentUsed, 100)}%"></span></div>
      <div class="item-row muted"><span>${money(item.spent)} spent</span><span>${money(item.budgeted)} budget</span></div>
    </div>
  `).join("");
}

function renderCharts(expensesByCategory, incomeVsExpenses) {
  if (expensePie) expensePie.destroy();
  if (monthlyBar) monthlyBar.destroy();
  const categoryLabels = (expensesByCategory || []).map(item => item.category);
  const categoryValues = (expensesByCategory || []).map(item => item.amount);
  expensePie = new Chart(document.getElementById("expensePie"), {
    type: "pie",
    data: {
      labels: categoryLabels,
      datasets: [{ data: categoryValues, backgroundColor: ["#147a63", "#d97706", "#2563eb", "#be123c", "#7c3aed", "#475467"] }]
    }
  });
  const months = (incomeVsExpenses || []).map(item => item.month);
  monthlyBar = new Chart(document.getElementById("monthlyBar"), {
    type: "bar",
    data: {
      labels: months,
      datasets: [
        { label: "Income", data: (incomeVsExpenses || []).map(item => item.income), backgroundColor: "#147a63" },
        { label: "Expenses", data: (incomeVsExpenses || []).map(item => item.expenses), backgroundColor: "#be123c" }
      ]
    },
    options: { plugins: { legend: { display: true } } }
  });
}

async function loadTransactions() {
  const params = new URLSearchParams();
  const month = document.getElementById("activeMonth").value;
  const start = document.getElementById("filterStart").value;
  const end = document.getElementById("filterEnd").value;
  if (start) params.set("start", start);
  if (end) params.set("end", end);
  if (!start && !end && month) {
    const bounds = monthBounds(month);
    params.set("start", bounds.start);
    params.set("end", bounds.end);
  }
  const query = document.getElementById("search").value;
  const category = document.getElementById("filterCategory").value;
  const type = document.getElementById("filterType").value;
  const minAmount = document.getElementById("minAmount").value;
  const maxAmount = document.getElementById("maxAmount").value;
  const sort = document.getElementById("sortBy").value;
  if (query) params.set("query", query);
  if (category) params.set("category", category);
  if (type) params.set("type", type);
  if (minAmount) params.set("minAmount", minAmount);
  if (maxAmount) params.set("maxAmount", maxAmount);
  if (sort) params.set("sort", sort);
  const transactions = await api(`/api/transactions?${params}`);
  document.getElementById("transactions").innerHTML = transactions.map(transaction => `
    <tr>
      <td>${transaction.transactionDate}</td>
      <td>${transaction.type}</td>
      <td>${transaction.category}</td>
      <td class="${transaction.type.toLowerCase()}">${money(transaction.amount)}</td>
      <td>${escapeHtml(transaction.description)}</td>
      <td>
        <button onclick="editTransactionFromJson('${encodeURIComponent(JSON.stringify(transaction))}')">Edit</button>
        <button onclick="deleteTransaction(${transaction.id})">Delete</button>
      </td>
    </tr>
  `).join("");
}

function editTransactionFromJson(payload) {
  editTransaction(JSON.parse(decodeURIComponent(payload)));
}

function editTransaction(transaction) {
  const form = document.getElementById("transactionForm");
  Object.entries(transaction).forEach(([key, value]) => {
    const field = form.elements[key];
    if (!field) return;
    if (field.type === "checkbox") field.checked = Boolean(value);
    else field.value = value ?? "";
  });
}

function resetTransactionForm() {
  document.getElementById("transactionForm").reset();
  setDefaults();
}

async function deleteTransaction(id) {
  await api(`/api/transactions/${id}`, { method: "DELETE" });
  await refresh();
}

async function loadBudgets() {
  const month = document.getElementById("activeMonth").value;
  const budgets = await api(`/api/budgets?month=${month}`);
  document.getElementById("budgets").innerHTML = budgets.map(budget => `
    <div class="item">
      <div class="item-row"><strong>${escapeHtml(budget.category)}</strong><span class="money">${money(budget.limitAmount)}</span></div>
      <div class="item-row muted"><span>${budget.budgetMonth}</span><button onclick="deleteBudget(${budget.id})">Delete</button></div>
    </div>
  `).join("");
}

async function deleteBudget(id) {
  await api(`/api/budgets/${id}`, { method: "DELETE" });
  await refresh();
}

async function copyPreviousBudget() {
  await api(`/api/budgets/copy-previous?month=${document.getElementById("activeMonth").value}`, { method: "POST" });
  await refresh();
}

async function saveTemplate() {
  await api(`/api/budgets/templates?name=${encodeURIComponent(document.getElementById("templateName").value)}&month=${document.getElementById("activeMonth").value}`, { method: "POST" });
}

async function applyTemplate() {
  await api(`/api/budgets/templates/apply?name=${encodeURIComponent(document.getElementById("templateName").value)}&month=${document.getElementById("activeMonth").value}`, { method: "POST" });
  await refresh();
}

async function loadAccounts() {
  accounts = await api("/api/accounts");
  const balances = await api("/api/accounts/balances");
  fillAccountSelects();
  document.getElementById("accounts").innerHTML = balances.map(row => `
    <div class="item"><div class="item-row"><strong>${escapeHtml(row.account.name)}</strong><span>${money(row.balance)}</span></div><span class="muted">${row.account.type}</span></div>
  `).join("");
}

async function loadGoals() {
  const goals = await api("/api/goals");
  document.getElementById("goals").innerHTML = goals.map(row => `
    <div class="item">
      <div class="item-row"><strong>${escapeHtml(row.goal.name)}</strong><span>${Math.round(row.progress)}%</span></div>
      <div class="progress"><span style="width:${Math.min(row.progress, 100)}%"></span></div>
      <div class="item-row muted"><span>${money(row.goal.currentAmount)} of ${money(row.goal.targetAmount)}</span><button onclick="deleteGoal(${row.goal.id})">Delete</button></div>
    </div>
  `).join("");
}

async function deleteGoal(id) {
  await api(`/api/goals/${id}`, { method: "DELETE" });
  await loadGoals();
}

async function loadBills() {
  const bills = await api("/api/bills");
  document.getElementById("bills").innerHTML = bills.map(bill => `
    <div class="item">
      <div class="item-row"><strong>${escapeHtml(bill.name)}</strong><span>${money(bill.amount)}</span></div>
      <div class="item-row muted"><span>${bill.dueDate} - ${bill.status}</span><button onclick="markBillPaid(${bill.id})">Paid</button></div>
    </div>
  `).join("");
}

async function markBillPaid(id) {
  await api(`/api/bills/${id}/paid`, { method: "POST" });
  await loadBills();
}

async function loadRecurring() {
  const recurring = await api("/api/recurring");
  document.getElementById("recurring").innerHTML = recurring.map(item => `
    <div class="item">
      <div class="item-row"><strong>${escapeHtml(item.description)}</strong><span>${money(item.amount)}</span></div>
      <div class="item-row muted"><span>${item.frequency} - next ${item.nextRunDate}</span><button onclick="deleteRecurring(${item.id})">Delete</button></div>
    </div>
  `).join("");
}

async function deleteRecurring(id) {
  await api(`/api/recurring/${id}`, { method: "DELETE" });
  await loadRecurring();
}

async function generateRecurring() {
  await api("/api/recurring/generate", { method: "POST" });
  await refresh();
}

async function quickExpense(amount) {
  await api("/api/transactions", {
    method: "POST",
    body: JSON.stringify({ transactionDate: today(), type: "EXPENSE", category: "OTHER", amount, description: `Quick expense ${money(amount)}`, accountId: accounts[0]?.id })
  });
  await refresh();
}

function mockReceipt() {
  const form = document.getElementById("transactionForm");
  form.elements.transactionDate.value = today();
  form.elements.type.value = "EXPENSE";
  form.elements.category.value = "FOOD";
  form.elements.amount.value = "18.75";
  form.elements.description.value = "Mock receipt scan";
}

async function importCsv() {
  const csv = document.getElementById("csvImport").value;
  await fetch("/api/reports/import/transactions.csv", { method: "POST", headers: { "Content-Type": "text/plain" }, body: csv });
  document.getElementById("csvImport").value = "";
  await refresh();
}

async function restoreBackup() {
  const rawJson = document.getElementById("restoreJson").value;
  if (!rawJson.trim()) return;
  if (!confirm("Restore will replace all current local finance data. Continue?")) return;
  await api("/api/reports/restore", { method: "POST", body: rawJson });
  document.getElementById("restoreJson").value = "";
  await refresh();
}

async function loadReports() {
  const month = document.getElementById("activeMonth").value;
  const [monthly, ytd, analytics] = await Promise.all([
    api(`/api/reports/income-expense?month=${month}`),
    api(`/api/reports/year-to-date?year=${month.slice(0, 4)}`),
    api("/api/reports/analytics")
  ]);
  document.getElementById("monthlyReportLink").href = `/api/reports/export/monthly-report.csv?month=${month}`;
  document.getElementById("insights").innerHTML = analytics.insights.map(insight => `<div class="alert">${escapeHtml(insight)}</div>`).join("");
  document.getElementById("reportSummary").textContent = JSON.stringify({ monthly, ytd, analytics }, null, 2);
}

async function refresh() {
  await loadAccounts();
  await Promise.all([loadDashboard(), loadTransactions(), loadBudgets(), loadGoals(), loadBills(), loadRecurring(), loadReports()]);
}

function setDefaults() {
  document.querySelector('#transactionForm [name="transactionDate"]').value = today();
  document.querySelector('#transactionForm [name="type"]').value = "EXPENSE";
  document.querySelector('#transactionForm [name="recurrenceFrequency"]').value = "MONTHLY";
  document.querySelector('#budgetForm [name="budgetMonth"]').value = document.getElementById("activeMonth").value;
  document.querySelector('#billForm [name="dueDate"]').value = today();
  document.querySelector('#recurringForm [name="nextRunDate"]').value = today();
}

async function init() {
  captureTokenFromUrl();
  document.getElementById("activeMonth").value = currentMonth();
  document.getElementById("loginButton").addEventListener("click", startGoogleAuth);
  document.getElementById("signupButton").addEventListener("click", startGoogleSignup);
  document.getElementById("logoutButton").addEventListener("click", logout);
  fillSelect('select[name="category"]', categories);
  fillSelect("#filterCategory", categories, "All categories");
  fillSelect('select[name="type"]', types);
  fillSelect("#filterType", types, "All types");
  fillSelect('select[name="recurrenceFrequency"]', recurrenceFrequencies);
  fillSelect('#accountForm select[name="type"]', accountTypes);

  bindForm("transactionForm", "/api/transactions", refresh);
  bindForm("budgetForm", "/api/budgets", refresh);
  bindForm("accountForm", "/api/accounts", refresh);
  bindForm("goalForm", "/api/goals", refresh);
  bindForm("billForm", "/api/bills", refresh);
  bindForm("recurringForm", "/api/recurring", refresh);
  bindForm("transferForm", "/api/accounts/transfer", refresh);

  document.getElementById("activeMonth").addEventListener("change", refresh);
  document.getElementById("themeToggle").addEventListener("click", () => document.body.classList.toggle("dark"));
  const user = await api("/api/auth/me");
  if (!user.authenticated) {
    document.body.classList.add("signed-out");
    document.getElementById("userLabel").textContent = "Sign in with Google to use the tracker";
    document.getElementById("logoutButton").hidden = true;
    return;
  }
  document.body.classList.remove("signed-out");
  document.getElementById("loginButton").hidden = true;
  document.getElementById("signupButton").hidden = true;
  document.getElementById("logoutButton").hidden = false;
  document.getElementById("userLabel").textContent = `${user.name} - ${user.authMode}`;
  setDefaults();
  await refresh();
}

init().catch(error => {
  console.error(error);
  alert("Unable to load finance tracker. Check the server logs for details.");
});
