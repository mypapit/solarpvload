"use strict";

const BATTERY_TYPES = {
  lifepo4: { label: "Lithium (LiFePO\u2084)", dod: 0.8 },
  agm:     { label: "AGM / Gel lead-acid", dod: 0.6 },
  flooded: { label: "Flooded lead-acid",  dod: 0.5 },
};

const MPPT_EFF = 0.95;
const STORE_KEY = "pvmppt.v1";

const DEFAULTS = {
  arrayW: 600,
  sunHrs: 5,
  battType: "lifepo4",
  volt: 24,
  capAh: 200,
  loadW: 300,
  loadHrs: 6,
  autonomy: 1,
  mpptA: 40,
  eff: 0.8,
};

const $ = (id) => document.getElementById(id);
const fields = Object.keys(DEFAULTS);
const els = {};
fields.forEach((k) => (els[k] = $(`f-${k}`)));

const fmt = (n, d = 1) =>
  Number.isFinite(n)
    ? n.toLocaleString("en-US", { minimumFractionDigits: 0, maximumFractionDigits: d })
    : "\u2014";

const fmtKwh = (wh) => {
  if (!Number.isFinite(wh)) return "\u2014";
  return wh >= 1000 ? `${fmt(wh / 1000, 2)} kWh` : `${fmt(wh, 0)} Wh`;
};

function readInputs() {
  return {
    arrayW: parseFloat(els.arrayW.value) || 0,
    sunHrs: parseFloat(els.sunHrs.value) || 0,
    battType: els.battType.value,
    volt: parseFloat(els.volt.value) || 0,
    capAh: parseFloat(els.capAh.value) || 0,
    loadW: parseFloat(els.loadW.value) || 0,
    loadHrs: parseFloat(els.loadHrs.value) || 0,
    autonomy: parseFloat(els.autonomy.value) || 0,
    mpptA: parseFloat(els.mpptA.value) || 0,
    eff: parseFloat(els.eff.value) || 0,
  };
}

function model(i) {
  const dod = BATTERY_TYPES[i.battType].dod;
  const demand = i.loadW * i.loadHrs;
  const gen = i.arrayW * i.sunHrs * i.eff;
  const usable = i.capAh * i.volt * dod;
  const autonomyNeed = demand * i.autonomy;
  const chargeCurrent = i.arrayW * MPPT_EFF / i.volt;
  const util = i.mpptA > 0 ? chargeCurrent / i.mpptA : Infinity;

  const coverage = demand > 0 ? gen / demand : Infinity;
  const autonomyCovered = demand > 0 ? usable / demand : Infinity;
  const surplus = gen - demand;
  const reqArray = demand > 0 ? demand / (i.sunHrs * i.eff) : 0;
  const reqAh = demand > 0 && i.autonomy > 0 ? demand * i.autonomy / (i.volt * dod) : 0;
  const reqMppt = i.volt > 0 ? i.arrayW * MPPT_EFF / i.volt : 0;
  const rechargeDays = surplus > 0 && usable > 0 ? usable / surplus : Infinity;

  return { dod, demand, gen, usable, autonomyNeed, chargeCurrent, util,
           coverage, autonomyCovered, surplus, reqArray, reqAh, reqMppt, rechargeDays };
}

function sevForCoverage(cov) {
  if (cov >= 1.6) return "warn";
  if (cov >= 0.95) return "ok";
  if (cov >= 0.8) return "warn";
  return "bad";
}

function sevForAutonomy(covDays, reqDays) {
  if (reqDays === 0) return "ok";
  const ratio = covDays / reqDays;
  if (ratio >= 1.15) return "ok";
  if (ratio >= 1) return "warn";
  return "bad";
}

function sevForUtil(util) {
  if (util > 1) return "bad";
  if (util > 0.8) return "warn";
  return "ok";
}

function buildAdvice(i, m) {
  const items = [];

  const covSev = sevForCoverage(m.coverage);
  if (m.demand <= 0) {
    items.push({
      sev: "ok",
      title: "No load to serve",
      body: "Set a load wattage and run hours to size against.",
    });
  } else if (covSev === "bad") {
    items.push({
      sev: "bad",
      title: "Enlarge the solar array",
      body: `Generation covers only <b>${fmt(m.coverage * 100, 0)}%</b> of daily demand. Raise panel power to at least <b>${fmt(Math.ceil(m.reqArray / 10) * 10, 0)} W</b> so the battery can refill between standbys.`,
    });
  } else if (covSev === "warn" && m.coverage < 1) {
    items.push({
      sev: "warn",
      title: "Array is short of demand",
      body: `Generation covers <b>${fmt(m.coverage * 100, 0)}%</b> of daily demand. Plan for at least <b>${fmt(Math.ceil(m.reqArray / 10) * 10, 0)} W</b> so the battery does not drain day after day.`,
    });
  } else if (covSev === "warn") {
    items.push({
      sev: "warn",
      title: "Array is well above demand",
      body: `Generation exceeds demand by <b>${fmtKwh(m.surplus)}</b> a day. Excess is curtailed once the battery is full \u2014 a smaller array saves cost without hurting standby time.`,
    });
  } else {
    items.push({
      sev: "ok",
      title: "Array covers daily demand",
      body: `Generation exceeds the load by <b>${fmtKwh(m.surplus)}</b> per day, leaving headroom to refill the battery.`,
    });
  }

  const autSev = sevForAutonomy(m.autonomyCovered, i.autonomy);
  if (i.autonomy > 0 && autSev === "bad") {
    items.push({
      sev: "bad",
      title: "Raise battery capacity",
      body: `The bank covers <b>${fmt(m.autonomyCovered, 1)}</b> of the required <b>${fmt(i.autonomy, 0)}</b> standby days. Use at least <b>${fmt(Math.ceil(m.reqAh / 10) * 10, 0)} Ah</b> at ${fmt(i.volt, 0)} V (${BATTERY_TYPES[i.battType].label}, ${fmt(BATTERY_TYPES[i.battType].dod * 100, 0)}% DoD).`,
    });
  } else if (i.autonomy > 0 && autSev === "warn") {
    items.push({
      sev: "warn",
      title: "Battery has little standby headroom",
      body: `The bank covers <b>${fmt(m.autonomyCovered, 1)}</b> of <b>${fmt(i.autonomy, 0)}</b> required days with a thin margin \u2014 consider <b>${fmt(Math.ceil(m.reqAh * 1.15 / 10) * 10, 0)} Ah</b> for safety.`,
    });
  } else if (i.autonomy > 0) {
    items.push({
      sev: "ok",
      title: "Battery meets standby requirement",
      body: `Usable energy (<b>${fmtKwh(m.usable)}</b>) carries the load for <b>${fmt(m.autonomyCovered, 1)}</b> days \u2014 at or above the <b>${fmt(i.autonomy, 0)}</b>-day target.`,
    });
  } else {
    items.push({
      sev: "ok",
      title: "Battery sized for the load",
      body: `Usable energy is <b>${fmtKwh(m.usable)}</b>. Standby days are set to 0, so no autonomy check is applied.`,
    });
  }

  const utilSev = sevForUtil(m.util);
  if (utilSev === "bad") {
    items.push({
      sev: "bad",
      title: "Upgrade the charge controller",
      body: `The array pushes <b>${fmt(m.chargeCurrent, 1)} A</b> at ${fmt(i.volt, 0)} V, above the <b>${fmt(i.mpptA, 0)} A</b> rating. Fit an MPPT of at least <b>${fmt(Math.ceil(m.reqMppt / 5) * 5, 0)} A</b>, or split the array across a second controller.`,
    });
  } else if (utilSev === "warn") {
    items.push({
      sev: "warn",
      title: "Controller is near its limit",
      body: `Charge current of <b>${fmt(m.chargeCurrent, 1)} A</b> uses <b>${fmt(m.util * 100, 0)}%</b> of the <b>${fmt(i.mpptA, 0)} A</b> rating. A larger MPPT gives headroom for hot days and future panels.`,
    });
  } else {
    items.push({
      sev: "ok",
      title: "Charge controller has headroom",
      body: `Charge current of <b>${fmt(m.chargeCurrent, 1)} A</b> uses <b>${fmt(m.util * 100, 0)}%</b> of the <b>${fmt(i.mpptA, 0)} A</b> rating.`,
    });
  }

  if (m.surplus > 0 && Number.isFinite(m.rechargeDays)) {
    items.push({
      sev: "ok",
      title: "Recharge time",
      body: `From empty, the bank refills in roughly <b>${fmt(m.rechargeDays, 1)}</b> sunny days at current surplus.`,
    });
  }

  const order = { bad: 0, warn: 1, ok: 2 };
  items.sort((a, b) => order[a.sev] - order[b.sev]);
  return items;
}

function worstSev(items) {
  const order = { bad: 0, warn: 1, ok: 2 };
  return items.reduce((worst, it) => (order[it.sev] < order[worst] ? it.sev : worst), "ok");
}

function render(results, advice) {
  const m = results;
  const sev = worstSev(advice);

  $("verdict").dataset.sev = sev;
  const stamp = { ok: "BALANCED", warn: "AT LIMIT", bad: "UNDERSIZED" }[sev];
  $("verdict-stamp").textContent = stamp;
  $("verdict-note").textContent = {
    ok: "Array, battery, and controller size for the demand.",
    warn: "The system holds, but one component has little margin \u2014 see advice.",
    bad: "One or more components cannot meet the demand \u2014 see advice.",
  }[sev];

  $("m-gen").textContent = fmtKwh(m.gen);
  $("m-demand").textContent = fmtKwh(m.demand);
  const netEl = $("m-net");
  netEl.textContent = m.surplus > 0 ? `+${fmtKwh(m.surplus)}` : fmtKwh(m.surplus);
  netEl.className = "mono " + (m.surplus > 0 ? "pos" : m.surplus < 0 ? "neg" : "");
  $("m-battery").textContent = fmtKwh(m.usable);
  $("m-autonomy").textContent = m.demand > 0 ? `${fmt(m.autonomyCovered, 1)} d / ${fmt(i.autonomy, 0)} d` : "\u2014";
  $("m-mppt").textContent = `${fmt(m.chargeCurrent, 1)} A / ${fmt(i.mpptA, 0)} A`;

  $("g-coverage-label").textContent = m.demand > 0 ? `${fmt(m.coverage * 100, 0)}%` : "\u2014";
  setGauge($("g-coverage"), m.demand > 0 ? Math.min(m.coverage * 100, 100) : 0, sevForCoverage(m.coverage));

  $("g-autonomy-label").textContent =
    i.autonomy > 0 ? `${fmt((m.autonomyCovered / i.autonomy) * 100, 0)}%` : "\u2014";
  setGauge($("g-autonomy"), i.autonomy > 0 ? Math.min((m.autonomyCovered / i.autonomy) * 100, 100) : 0, sevForAutonomy(m.autonomyCovered, i.autonomy));

  $("g-util-label").textContent = `${fmt(m.util * 100, 0)}%`;
  setGauge($("g-util"), Math.min(m.util * 100, 100), sevForUtil(m.util));

  renderSchematic(m);

  const list = $("advice-list");
  list.innerHTML = "";
  advice.forEach((it) => {
    const li = document.createElement("li");
    li.className = "advice-item";
    li.dataset.sev = it.sev;
    const tick = document.createElement("span");
    tick.className = "advice-item__tick";
    tick.textContent = { ok: "\u2713", warn: "!", bad: "\u25b3" }[it.sev];
    const body = document.createElement("div");
    const title = document.createElement("p");
    title.className = "advice-item__title";
    title.textContent = it.title;
    const text = document.createElement("p");
    text.className = "advice-item__body";
    text.innerHTML = it.body;
    body.append(title, text);
    li.append(tick, body);
    list.append(li);
  });
}

function setGauge(el, pct, sev) {
  el.style.width = `${pct}%`;
  el.className = "gauge__fill " + sev;
}

function renderSchematic(m) {
  $("sc-sun").textContent = `${fmt(m.gen > 0 ? parseFloat(els.sunHrs.value) : 0, 1)} h`;
  $("sc-array").textContent = `${fmt(i.arrayW, 0)} W`;
  $("sc-mppt").textContent = `${fmt(m.chargeCurrent, 1)} A`;
  $("sc-battery").textContent = fmtKwh(m.usable);
  $("sc-load").textContent = fmtKwh(m.demand);
  $("sc-flow-mppt").textContent = `\u2192 ${fmt(m.chargeCurrent, 1)} A`;
  $("sc-flow-load").textContent = `${i.volt > 0 && i.loadW > 0 ? fmt(i.loadW / i.volt, 1) : 0} A \u2192`;
}

function persist() {
  const data = {};
  fields.forEach((k) => (data[k] = els[k].value));
  try { localStorage.setItem(STORE_KEY, JSON.stringify(data)); } catch (_) {}
}

function applyStored() {
  try {
    const raw = localStorage.getItem(STORE_KEY);
    if (!raw) return;
    const data = JSON.parse(raw);
    fields.forEach((k) => {
      if (data[k] !== undefined) els[k].value = data[k];
    });
  } catch (_) {}
}

function compute() {
  i = readInputs();
  const results = model(i);
  const advice = buildAdvice(i, results);
  render(results, advice);
}

function reset() {
  fields.forEach((k) => (els[k].value = DEFAULTS[k]));
  try { localStorage.removeItem(STORE_KEY); } catch (_) {}
  compute();
}

let i = readInputs();

function setFieldError(key, message) {
  const err = $(`e-${key}`);
  const ctrl = $(`c-${key}`);
  if (!err || !ctrl) return;
  if (message) {
    err.textContent = message;
    err.classList.add("show");
    ctrl.classList.add("invalid");
    els[key].setAttribute("aria-invalid", "true");
  } else {
    err.textContent = "";
    err.classList.remove("show");
    ctrl.classList.remove("invalid");
    els[key].removeAttribute("aria-invalid");
  }
}

function validateField(key) {
  const el = els[key];
  const min = parseFloat(el.min);
  const max = parseFloat(el.max);
  if (!Number.isFinite(min) && !Number.isFinite(max)) return;
  const v = parseFloat(el.value);
  const unit = el.closest(".field__ctrl")?.querySelector(".unit")?.textContent ?? "";
  if (!Number.isFinite(v)) {
    setFieldError(key, `Enter a number between ${min} and ${max} ${unit}.`);
  } else if (v < min || v > max) {
    setFieldError(key, `Use a value between ${min} and ${max} ${unit} — ${v} is outside the range.`);
  } else {
    setFieldError(key, "");
  }
}

const NUMERIC_FIELDS = fields.filter((k) => els[k].type === "number");

NUMERIC_FIELDS.forEach((k) => {
  els[k].addEventListener("blur", () => validateField(k));
  els[k].addEventListener("input", () => { setFieldError(k, ""); persist(); compute(); });
});

$("btn-reset").addEventListener("click", reset);

applyStored();
compute();