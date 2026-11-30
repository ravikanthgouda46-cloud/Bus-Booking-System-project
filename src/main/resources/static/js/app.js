const API = '/api/v1';
const BOOKINGS = API + '/bus-bookings';
const MAX_SEATS = 6;
const $ = (id) => document.getElementById(id);
const esc = (v) => String(v ?? '').replace(/[&<>"']/g, (c) => ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
const inr = (n) => '₹' + Number(n).toLocaleString('en-IN', { maximumFractionDigits: 2 });
const inr2 = (n) => '₹' + Number(n).toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

function dateStr(offset = 0) {
  const d = new Date();
  d.setDate(d.getDate() + offset);
  d.setMinutes(d.getMinutes() - d.getTimezoneOffset());
  return d.toISOString().slice(0, 10);
}
const todayStr = () => dateStr(0);
function parseDate(s) { const [y, m, d] = s.split('-').map(Number); return new Date(y, m - 1, d); }
const fmtDate = (s) => parseDate(s).toLocaleDateString('en-IN', { day: '2-digit', month: 'short', year: 'numeric' });
const fmtLong = (s) => parseDate(s).toLocaleDateString('en-IN', { weekday: 'short', day: '2-digit', month: 'short', year: 'numeric' });
const fmtDur = (m) => Math.floor(m / 60) + 'h' + (m % 60 ? ' ' + (m % 60) + 'm' : '');
const seatLabel = (n) => (n <= 25 ? 'L' + n : 'U' + (n - 25));

const toastEl = new bootstrap.Toast($('toast'), { delay: 3500 });
function toast(msg, isError = false) {
  $('toastBody').textContent = msg;
  $('toast').classList.toggle('error', isError);
  toastEl.show();
}

/* Checks response.ok first; never calls json() on an empty 204 body */
async function request(url, options = {}) {
  const res = await fetch(url, { headers: { 'Content-Type': 'application/json' }, ...options });
  if (!res.ok) {
    let err = { message: 'Request failed (' + res.status + ')' };
    try { err = await res.json(); } catch (x) { /* empty body */ }
    const e = new Error(err.message || 'Request failed');
    e.fieldErrors = err.fieldErrors || {};
    throw e;
  }
  return res.status === 204 ? null : res.json();
}

/* ================= navigation ================= */
document.querySelectorAll('.navbtn').forEach((b) => b.addEventListener('click', () => showView(b.dataset.view)));
function showView(v) {
  document.querySelectorAll('.navbtn').forEach((b) => b.classList.toggle('active', b.dataset.view === v));
  $('viewBook').classList.toggle('d-none', v !== 'book');
  $('viewManage').classList.toggle('d-none', v !== 'manage');
  if (v === 'manage') loadAll();
}

/* ================= routes / search form ================= */
let routes = [];
let current = null; // { source, dest, date }

async function loadRoutes() {
  try {
    routes = await request(API + '/routes');
    const cities = [...new Set(routes.flatMap((r) => [r.source, r.destination]))].sort();
    $('cityList').innerHTML = cities.map((c) => `<option value="${esc(c)}">`).join('');

    const popular = [['Bengaluru', 'Mysuru'], ['Bengaluru', 'Mangaluru'], ['Hubballi', 'Belagavi'], ['Bagalkot', 'Bengaluru'],
      ['Vijayapura', 'Mangaluru'], ['Hubballi', 'Moodabidri'], ['Bengaluru', 'Hubballi'], ['Mysuru', 'Hassan']];
    $('popularRoutes').innerHTML = popular.map(([s, d]) => {
      const r = routes.find((x) => x.source === s && x.destination === d);
      return r ? `<div class="col-6 col-md-4 col-lg-3"><button class="route-card" data-s="${s}" data-d="${d}">
        <span><b>${s}</b> to <b>${d}</b><br><small>${r.distanceKm} km</small></span><i class="bi bi-chevron-right"></i></button></div>` : '';
    }).join('');

    const bySrc = {};
    routes.forEach((r) => (bySrc[r.source] ||= []).push(r));
    $('routeIndex').innerHTML = Object.keys(bySrc).sort().map((s) =>
      `<div class="src">${esc(s)}</div>` + bySrc[s].map((r) => `<span class="chip" data-s="${esc(s)}" data-d="${esc(r.destination)}">${esc(r.destination)}</span>`).join('')
    ).join('');
  } catch (e) { toast('Could not load routes: ' + e.message, true); }
}

function setDate(offset) { $('sDate').value = dateStr(offset); markQuick(); }
function markQuick() {
  $('btnToday').classList.toggle('on', $('sDate').value === dateStr(0));
  $('btnTomorrow').classList.toggle('on', $('sDate').value === dateStr(1));
}
$('btnToday').addEventListener('click', () => setDate(0));
$('btnTomorrow').addEventListener('click', () => setDate(1));
$('sDate').addEventListener('change', markQuick);
$('btnSwap').addEventListener('click', () => { const t = $('sSource').value; $('sSource').value = $('sDest').value; $('sDest').value = t; });

function pickRoute(e) {
  const el = e.target.closest('[data-s]');
  if (!el) return;
  $('sSource').value = el.dataset.s;
  $('sDest').value = el.dataset.d;
  window.scrollTo({ top: 0, behavior: 'smooth' });
  doSearch();
}
$('popularRoutes').addEventListener('click', pickRoute);
$('routeIndex').addEventListener('click', pickRoute);

$('searchForm').addEventListener('submit', (e) => { e.preventDefault(); doSearch(); });

/* ================= search + results ================= */
let results = [];
let sortKey = 'dep';
let openBus = null; // { busNumber, map, selected: Map, names: Map }

function searchError(msg) {
  $('searchError').textContent = msg;
  $('searchError').classList.toggle('d-none', !msg);
}

async function doSearch(quiet = false) {
  const source = $('sSource').value.trim(), dest = $('sDest').value.trim(), date = $('sDate').value;
  searchError('');
  if (!source || !dest) return searchError('Enter both source and destination.');
  if (source.toLowerCase() === dest.toLowerCase()) return searchError('Source and destination must be different.');
  if (!date) return searchError('Pick a travel date.');
  if (date < todayStr()) return searchError('Travel date cannot be in the past.');

  try {
    results = await request(`${API}/buses/search?` + new URLSearchParams({ source, dest, travelDate: date }));
    current = { source, dest, date };
    if (!quiet) resetFilters();
    $('popular').classList.add('d-none');
    $('results').classList.remove('d-none');
    renderResults();
  } catch (e) { searchError(e.message); }
}

/* ---- filters ---- */
function resetFilters() {
  document.querySelectorAll('#filters input[type=checkbox]').forEach((c) => (c.checked = false));
  const prices = results.map((b) => Number(b.minFare));
  const max = prices.length ? Math.max(...prices) + 200 : 2000, min = prices.length ? Math.min(...prices) : 0;
  const pr = $('priceRange');
  pr.min = min; pr.max = max; pr.step = 10; pr.value = max;
  $('priceLabel').textContent = inr(max);
  const ops = [...new Set(results.map((b) => b.operator))].sort();
  $('opFilters').innerHTML = ops.map((o) => `<label><input type="checkbox" data-fop="${esc(o)}"> ${esc(o)}</label>`).join('');
}
$('filters').addEventListener('change', (e) => {
  if (e.target.id === 'priceRange') $('priceLabel').textContent = inr(e.target.value);
  renderResults();
});
$('filters').addEventListener('input', (e) => { if (e.target.id === 'priceRange') { $('priceLabel').textContent = inr(e.target.value); renderResults(); } });
$('btnClearFilters').addEventListener('click', () => { resetFilters(); renderResults(); });
document.querySelectorAll('.sortbtn').forEach((b) => b.addEventListener('click', () => {
  document.querySelectorAll('.sortbtn').forEach((x) => x.classList.toggle('active', x === b));
  sortKey = b.dataset.sort;
  renderResults();
}));

const depMin = (b) => { const [h, m] = b.departureTime.split(':').map(Number); return h * 60 + m; };
function timeBucket(b) { const m = depMin(b); return m < 600 ? 0 : m < 1020 ? 1 : m < 1380 ? 2 : 3; }
function applyFilters() {
  const types = [...document.querySelectorAll('[data-ftype]:checked')].map((c) => c.dataset.ftype);
  const times = [...document.querySelectorAll('[data-ftime]:checked')].map((c) => Number(c.dataset.ftime));
  const ops = [...document.querySelectorAll('[data-fop]:checked')].map((c) => c.dataset.fop);
  const max = Number($('priceRange').value);
  const list = results.filter((b) => {
    const isAc = b.busType.startsWith('AC');
    const tOk = !types.length || types.some((t) => (t === 'ac' && isAc) || (t === 'nonac' && !isAc)
      || (t === 'sleeper' && b.busType.includes('Sleeper')) || (t === 'seater' && b.busType.includes('Seater')));
    return tOk && (!times.length || times.includes(timeBucket(b))) && (!ops.length || ops.includes(b.operator)) && Number(b.minFare) <= max;
  });
  const sorters = {
    dep: (a, b) => depMin(a) - depMin(b),
    price: (a, b) => a.minFare - b.minFare,
    seats: (a, b) => b.availableSeats - a.availableSeats,
    rating: (a, b) => b.rating - a.rating
  };
  return list.sort(sorters[sortKey]);
}

function busCard(b) {
  const low = b.availableSeats <= 10;
  return `
  <article class="bus-card" data-bus="${esc(b.busNumber)}">
    <div class="bus-main">
      <div class="bus-info">
        <h3>${esc(b.operator)}</h3>
        <div class="muted">${esc(b.busType)}</div>
        <div class="mt-1"><span class="bus-tag">${esc(b.busNumber)}</span> ${b.busType.startsWith('AC') ? '<span class="badge-ac"><i class="bi bi-snow2"></i> AC</span>' : ''}</div>
      </div>
      <div class="bus-time"><strong>${b.departureTime}</strong><span class="dur">${fmtDur(b.durationMinutes)}</span>
        <strong>${b.arrivalTime}${b.dayOffset ? '<sup>+' + b.dayOffset + '</sup>' : ''}</strong></div>
      <div class="bus-rate"><span class="rating"><i class="bi bi-star-fill"></i> ${Number(b.rating).toFixed(1)}</span><small><i class="bi bi-person"></i> ${b.ratingCount}</small></div>
      <div class="bus-price"><small>From</small><strong>${inr(b.minFare)}</strong></div>
      <div class="bus-action">
        <button class="btn btn-signal w-100" data-select="${esc(b.busNumber)}">Select seats</button>
        <div class="seats-left ${low ? 'low' : ''}"><i class="bi bi-person-fill-check"></i> ${b.availableSeats} seats left</div>
      </div>
    </div>
    <div class="seat-panel d-none"></div>
  </article>`;
}

function renderResults() {
  const list = applyFilters();
  openBus = null;
  $('resTitle').textContent = `${current.source} to ${current.dest}`;
  $('resSub').textContent = `${fmtLong(current.date)} | ${list.length} of ${results.length} buses`;
  if (!results.length) {
    const alt = routes.filter((r) => r.source.toLowerCase() === current.source.toLowerCase());
    $('busList').innerHTML = `<div class="panel empty"><i class="bi bi-bus-front"></i>
      <p class="mb-2"><b>No buses found</b> for ${esc(current.source)} to ${esc(current.dest)} on ${fmtDate(current.date)}.</p>
      ${alt.length ? `<p class="mb-1">Buses from ${esc(current.source)} go to:</p>` + alt.map((r) => `<span class="chip" data-s="${esc(r.source)}" data-d="${esc(r.destination)}">${esc(r.destination)}</span>`).join('') : '<p class="mb-0">Try another city or date.</p>'}</div>`;
    return;
  }
  $('busList').innerHTML = list.length ? list.map(busCard).join('')
    : '<div class="panel empty"><i class="bi bi-funnel"></i><p class="mb-0">No buses match these filters. Clear a filter to see more.</p></div>';
}
$('busList').addEventListener('click', (e) => {
  const chip = e.target.closest('.chip');
  if (chip) return pickRoute(e);
  const sel = e.target.closest('[data-select]');
  if (sel) return toggleBus(sel.dataset.select);
  const seat = e.target.closest('.seat-btn');
  if (seat) return toggleSeat(Number(seat.dataset.seat), seat);
  if (e.target.closest('[data-book]')) return bookSeats();
});
$('busList').addEventListener('input', (e) => {
  if (e.target.dataset.name && openBus) openBus.names.set(Number(e.target.dataset.name), e.target.value);
});

/* ================= seat map ================= */
const cardOf = (bn) => document.querySelector(`.bus-card[data-bus="${CSS.escape(bn)}"]`);

function closeBus() {
  if (!openBus) return;
  const c = cardOf(openBus.busNumber);
  if (c) { c.classList.remove('open'); c.querySelector('.seat-panel').classList.add('d-none'); c.querySelector('[data-select]').textContent = 'Select seats'; }
  openBus = null;
}

async function toggleBus(bn) {
  if (openBus && openBus.busNumber === bn) return closeBus();
  closeBus();
  const card = cardOf(bn), panel = card.querySelector('.seat-panel');
  card.classList.add('open');
  card.querySelector('[data-select]').textContent = 'Hide seats';
  panel.classList.remove('d-none');
  panel.innerHTML = '<div class="text-center p-4"><div class="spinner-border text-secondary"></div></div>';
  try {
    const map = await request(`${API}/buses/${encodeURIComponent(bn)}/seats?` + new URLSearchParams({ travelDate: current.date }));
    openBus = { busNumber: bn, map, selected: new Map(), names: new Map() };
    renderSeatPanel(panel);
  } catch (e) { closeBus(); toast(e.message, true); }
}

function seatCell(s) {
  const sel = openBus.selected.has(s.seatNumber);
  return `<div class="seat-wrap"><button type="button" class="seat-btn ${sel ? 'selected' : ''}" data-seat="${s.seatNumber}" ${s.booked ? 'disabled' : ''}
    aria-label="Seat ${s.label} ${s.booked ? 'sold out' : inr(s.fare)}">${s.booked ? '<i class="bi bi-x-lg"></i>' : inr(s.fare)}</button><small>${s.label}</small></div>`;
}
function deckHtml(deck, title) {
  const seats = openBus.map.seats.filter((s) => s.deck === deck);
  const rows = Math.max(...seats.map((s) => s.row)) + 1;
  let cells = '';
  for (let r = 0; r < rows; r++) {
    for (let c = 0; c < 3; c++) {
      const s = seats.find((x) => x.row === r && x.col === c);
      cells += s ? seatCell(s) : '<div></div>';
      if (deck === 'LOWER' && c === 0) cells += '<div class="walk"></div>';
    }
  }
  const free = seats.filter((s) => !s.booked).length;
  return `<div class="deck"><div class="deck-title"><span>${title}</span><span class="muted">${free} free${deck === 'LOWER' ? ' | <i class="bi bi-record-circle"></i> Driver' : ''}</span></div>
    <div class="${deck === 'LOWER' ? 'grid-lower' : 'grid-upper'}">${cells}</div></div>`;
}

function renderSeatPanel(panel) {
  const b = openBus.map.bus;
  panel.innerHTML = `<div class="row g-3">
    <div class="col-lg-8">
      <div class="legend"><span><i></i> Available</span><span><i class="s"></i> Selected</span><span><i class="b"></i> Sold out</span>
        <span>Lower single ${inr(Number(b.minFare) + 200)} | Lower double ${inr(Number(b.minFare) + 100)} | Upper ${inr(b.minFare)}</span></div>
      <div class="row g-3"><div class="col-md-6">${deckHtml('LOWER', 'Lower deck')}</div><div class="col-md-6">${deckHtml('UPPER', 'Upper deck')}</div></div>
    </div>
    <div class="col-lg-4"><div class="summary" id="summary"></div></div></div>`;
  renderSummary();
}

function toggleSeat(n, btn) {
  const { selected, map } = openBus;
  if (selected.has(n)) { selected.delete(n); btn.classList.remove('selected'); }
  else {
    if (selected.size >= MAX_SEATS) return toast(`You can select up to ${MAX_SEATS} seats.`, true);
    selected.set(n, map.seats.find((s) => s.seatNumber === n));
    btn.classList.add('selected');
  }
  renderSummary();
}

function renderSummary() {
  const { selected, names, map } = openBus;
  const b = map.bus;
  const head = `<div class="mb-2"><b>${esc(b.source)} to ${esc(b.destination)}</b><div class="muted">${fmtLong(map.travelDate)} | ${b.departureTime}</div></div>`;
  if (!selected.size) { $('summary').innerHTML = head + '<p class="muted mb-0">Pick up to 6 seats on the bus layout to continue.</p>'; return; }
  const seats = [...selected.values()].sort((x, y) => x.seatNumber - y.seatNumber);
  const total = seats.reduce((t, s) => t + Number(s.fare), 0);
  $('summary').innerHTML = head + seats.map((s) => `
    <div class="sum-row"><span class="lbl">${s.label}</span>
      <input class="form-control form-control-sm" data-name="${s.seatNumber}" maxlength="100" placeholder="Passenger name" value="${esc(names.get(s.seatNumber) || '')}">
      <span class="f">${inr(s.fare)}</span></div>`).join('') +
    `<div class="sum-total"><span>Total (${seats.length} seat${seats.length > 1 ? 's' : ''})</span><span>${inr(total)}</span></div>
     <div class="alert alert-danger py-2 mt-2 mb-0 d-none" id="bookError"></div>
     <button class="btn btn-signal w-100 mt-2" data-book id="btnBook">Book ${seats.length} seat${seats.length > 1 ? 's' : ''}</button>`;
}

async function bookSeats() {
  const { selected, names, map } = openBus;
  const seats = [...selected.values()].sort((x, y) => x.seatNumber - y.seatNumber);
  const err = $('bookError');
  err.classList.add('d-none');
  const missing = seats.find((s) => !(names.get(s.seatNumber) || '').trim());
  if (missing) { err.textContent = `Enter the passenger name for seat ${missing.label}.`; err.classList.remove('d-none'); return; }

  const b = map.bus;
  const tickets = seats.map((s) => ({
    passengerName: names.get(s.seatNumber).trim(), busNumber: b.busNumber, source: b.source, destination: b.destination,
    travelDate: map.travelDate, seatNumber: s.seatNumber, ticketFare: Number(s.fare)
  }));
  $('btnBook').disabled = true;
  try {
    const saved = await request(BOOKINGS + '/batch', { method: 'POST', body: JSON.stringify({ tickets }) });
    const total = saved.reduce((t, x) => t + Number(x.ticketFare), 0);
    $('successBody').innerHTML = `<p class="mb-2"><b>${esc(b.operator)}</b> | ${esc(b.source)} to ${esc(b.destination)}<br>
      <span class="muted">${fmtLong(map.travelDate)}, departs ${b.departureTime} | ${esc(b.busNumber)}</span></p>` +
      saved.map((x) => `<div class="tk"><span><b>#${x.bookingId}</b> ${esc(x.passengerName)}</span><span>Seat <b>${seatLabel(x.seatNumber)}</b> | ${inr2(x.ticketFare)}</span></div>`).join('') +
      `<div class="d-flex justify-content-between fw-bold mt-2"><span>Total paid</span><span>${inr2(total)}</span></div>`;
    bootstrap.Modal.getOrCreateInstance($('successModal')).show();
    const bn = b.busNumber;
    await doSearch(true);          // refresh seats-left counts
    if (cardOf(bn)) toggleBus(bn); // reopen seat map with the new sold-out seats
  } catch (e) {
    err.textContent = e.message;
    err.classList.remove('d-none');
    $('btnBook').disabled = false;
  }
}
$('btnSeeBookings').addEventListener('click', () => { bootstrap.Modal.getInstance($('successModal')).hide(); showView('manage'); });

/* ================= manage bookings ================= */
const ticketModal = new bootstrap.Modal($('ticketModal'));
const deleteModal = new bootstrap.Modal($('deleteModal'));
let pendingDeleteId = null;

function render(list, title) {
  $('tableTitle').textContent = title;
  $('btnClear').classList.toggle('d-none', title === 'All tickets');
  $('loader').classList.add('d-none');
  $('empty').classList.toggle('d-none', list.length > 0);
  $('tbody').innerHTML = list.map((b) => `
    <tr><td>#${b.bookingId}</td><td>${esc(b.passengerName)}</td>
      <td><span class="bus-tag">${esc(b.busNumber)}</span></td>
      <td class="route">${esc(b.source)} <i class="bi bi-arrow-right-short"></i> ${esc(b.destination)}</td>
      <td>${fmtDate(b.travelDate)}</td><td><span class="seat">${seatLabel(b.seatNumber)}</span></td>
      <td class="text-end fare">${inr2(b.ticketFare)}</td>
      <td class="text-end text-nowrap">
        <button class="btn btn-sm btn-outline-dark me-1" data-edit="${b.bookingId}"><i class="bi bi-pencil-square"></i> Edit</button>
        <button class="btn btn-sm btn-outline-danger" data-del="${b.bookingId}"><i class="bi bi-x-octagon"></i> Cancel</button></td></tr>`).join('');
}
function renderStats(all) {
  $('stTickets').textContent = all.length;
  $('stRevenue').textContent = inr(all.reduce((s, b) => s + Number(b.ticketFare), 0));
  $('stBuses').textContent = new Set(all.map((b) => b.busNumber)).size;
  $('stRoutes').textContent = new Set(all.map((b) => (b.source + '>' + b.destination).toLowerCase())).size;
}
async function loadAll() {
  $('loader').classList.remove('d-none');
  try {
    const list = (await request(BOOKINGS)).sort((a, b) => b.bookingId - a.bookingId);
    renderStats(list);
    render(list, 'All tickets');
  } catch (e) { $('loader').classList.add('d-none'); toast(e.message, true); }
}
async function runReport(path, params, title) {
  $('loader').classList.remove('d-none');
  try { render(await request(`${BOOKINGS}/reports/${path}?` + new URLSearchParams(params)), title); }
  catch (e) { $('loader').classList.add('d-none'); toast(e.message, true); }
}
$('formRoute').addEventListener('submit', (e) => {
  e.preventDefault();
  const source = $('rSource').value.trim(), dest = $('rDest').value.trim();
  runReport('route', { source, dest }, `Route: ${source} to ${dest}`);
});
$('formDate').addEventListener('submit', (e) => {
  e.preventDefault();
  const travelDate = $('rDate').value;
  runReport('date', { travelDate }, `Travel date: ${fmtDate(travelDate)}`);
});
$('formPassenger').addEventListener('submit', (e) => {
  e.preventDefault();
  const passengerName = $('rPassenger').value.trim();
  runReport('passenger', { passengerName }, `Passenger: ${passengerName}`);
});
$('btnClear').addEventListener('click', loadAll);

const FIELDS = ['passengerName', 'busNumber', 'source', 'destination', 'travelDate', 'seatNumber', 'ticketFare'];
function clearErrors() { $('formAlert').classList.add('d-none'); FIELDS.forEach((f) => $(f).classList.remove('is-invalid')); }
function fieldError(f, msg) { $(f).classList.add('is-invalid'); $(f).parentElement.querySelector('.invalid-feedback').textContent = msg; }
function openForm(b) {
  clearErrors();
  $('ticketForm').reset();
  $('travelDate').min = todayStr();
  $('bookingId').value = b ? b.bookingId : '';
  $('modalTitle').textContent = b ? 'Edit ticket #' + b.bookingId : 'Add ticket';
  if (b) FIELDS.forEach((f) => ($(f).value = b[f]));
  ticketModal.show();
}
$('btnNew').addEventListener('click', () => openForm(null));

function validateClient(d) {
  let ok = true;
  const need = (f, cond, msg) => { if (!cond) { fieldError(f, msg); ok = false; } };
  need('passengerName', d.passengerName.length > 0, 'Enter the passenger name');
  need('busNumber', d.busNumber.length > 0, 'Enter the bus number');
  need('source', d.source.length > 0, 'Enter the source');
  need('destination', d.destination.length > 0, 'Enter the destination');
  if (d.source && d.destination && d.source.toLowerCase() === d.destination.toLowerCase()) { fieldError('destination', 'Destination must differ from source'); ok = false; }
  need('travelDate', d.travelDate !== '', 'Pick a travel date');
  if (d.travelDate) need('travelDate', d.travelDate >= todayStr(), 'Travel date cannot be in the past');
  need('seatNumber', Number.isInteger(d.seatNumber) && d.seatNumber >= 1 && d.seatNumber <= 50, 'Seat must be between 1 and 50');
  need('ticketFare', d.ticketFare > 0, 'Fare must be greater than 0');
  return ok;
}
$('ticketForm').addEventListener('submit', async (e) => {
  e.preventDefault();
  clearErrors();
  const data = {
    passengerName: $('passengerName').value.trim(), busNumber: $('busNumber').value.trim(),
    source: $('source').value.trim(), destination: $('destination').value.trim(), travelDate: $('travelDate').value,
    seatNumber: parseInt($('seatNumber').value, 10), ticketFare: parseFloat($('ticketFare').value)
  };
  if (!validateClient(data)) return;
  const id = $('bookingId').value;
  $('btnSave').disabled = true;
  try {
    await request(id ? `${BOOKINGS}/${id}` : BOOKINGS, { method: id ? 'PUT' : 'POST', body: JSON.stringify(data) });
    ticketModal.hide();
    toast(id ? 'Ticket updated' : 'Ticket added');
    loadAll();
  } catch (err) {
    Object.entries(err.fieldErrors).forEach(([f, m]) => FIELDS.includes(f) && fieldError(f, m));
    $('formAlert').textContent = err.message;
    $('formAlert').classList.remove('d-none');
  } finally { $('btnSave').disabled = false; }
});

$('tbody').addEventListener('click', async (e) => {
  const edit = e.target.closest('[data-edit]'), del = e.target.closest('[data-del]');
  try {
    if (edit) openForm(await request(`${BOOKINGS}/${edit.dataset.edit}`));
    if (del) {
      const b = await request(`${BOOKINGS}/${del.dataset.del}`);
      pendingDeleteId = b.bookingId;
      $('deleteText').textContent = `Ticket #${b.bookingId} for ${b.passengerName} (${b.source} to ${b.destination}, seat ${seatLabel(b.seatNumber)}) will be removed.`;
      deleteModal.show();
    }
  } catch (err) { toast(err.message, true); }
});
$('btnConfirmDelete').addEventListener('click', async () => {
  try {
    await request(`${BOOKINGS}/${pendingDeleteId}`, { method: 'DELETE' });
    deleteModal.hide();
    toast('Ticket cancelled');
    loadAll();
  } catch (err) { toast(err.message, true); }
});

/* ================= init ================= */
$('sDate').min = todayStr();
setDate(1);
loadRoutes();
