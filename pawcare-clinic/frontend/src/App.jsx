import { useEffect, useRef, useState } from "react";

const INITIAL_FORM = {
  petName: "",
  ownerName: "",
  kennelType: "SMALL",
  checkInDate: "2026-12-24",
  nights: 2,
};

const ACTION_LABELS = {
  reschedule: "Đổi lịch",
  cancel: "Huỷ đơn",
  complete: "Hoàn tất",
  history: "Lịch sử đổi lịch",
};

const money = new Intl.NumberFormat("vi-VN", { style: "currency", currency: "VND" });

async function request(path, options = {}) {
  const response = await fetch(`/api${path}`, options);
  const data = await response.json().catch(() => null);
  if (!response.ok || data === null) {
    throw new Error(data?.error || `Không nhận được phản hồi từ máy chủ (${response.status}).`);
  }
  return data;
}

function post(path, body) {
  return request(path, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify(body),
  });
}

export default function App() {
  const [today, setToday] = useState("");
  const [stays, setStays] = useState(null);
  const [form, setForm] = useState(INITIAL_FORM);
  const [filter, setFilter] = useState({ petName: "", status: "" });
  const [appliedFilter, setAppliedFilter] = useState("");
  const [reportDate, setReportDate] = useState("2026-12-26");
  const [report, setReport] = useState(null);
  const [reportQuery, setReportQuery] = useState(null);
  const [banner, setBanner] = useState(null);
  const [action, setAction] = useState(null);
  const [actionValue, setActionValue] = useState("");
  const [history, setHistory] = useState(null);
  const [busy, setBusy] = useState(false);
  const [revision, setRevision] = useState(0);
  const actionPanel = useRef(null);

  useEffect(() => {
    actionPanel.current?.scrollIntoView({ block: "nearest" });
  }, [action]);

  useEffect(() => {
    const controller = new AbortController();
    request("/health", { signal: controller.signal })
      .then((data) => setToday(data.today))
      .catch((error) => {
        if (!controller.signal.aborted) setBanner({ type: "err", text: error.message });
      });
    return () => controller.abort();
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    request(`/stays${appliedFilter}`, { signal: controller.signal })
      .then(setStays)
      .catch((error) => {
        if (!controller.signal.aborted) setBanner({ type: "err", text: error.message });
      });
    return () => controller.abort();
  }, [appliedFilter, revision]);

  useEffect(() => {
    if (!reportQuery) return;
    const controller = new AbortController();
    request(`/reports/daily?${new URLSearchParams(reportQuery)}`, { signal: controller.signal })
      .then(setReport)
      .catch((error) => {
        if (!controller.signal.aborted) setBanner({ type: "err", text: error.message });
      });
    return () => controller.abort();
  }, [reportQuery, revision]);

  async function runMutation(work) {
    setBusy(true);
    setBanner(null);
    try {
      await work();
      setRevision((previous) => previous + 1);
    } catch (error) {
      setBanner({ type: "err", text: error.message });
    } finally {
      setBusy(false);
    }
  }

  function createStay(event) {
    event.preventDefault();
    runMutation(async () => {
      const stay = await post("/stays", { ...form, nights: Number(form.nights) });
      setForm((current) => ({ ...current, petName: "", ownerName: "" }));
      setBanner({ type: "ok", text: `Đã đặt đơn #${stay.id} với giá ${money.format(stay.totalPrice)}.` });
    });
  }

  function applyFilter(event) {
    event.preventDefault();
    const query = new URLSearchParams();
    if (filter.petName) query.set("petName", filter.petName);
    if (filter.status) query.set("status", filter.status);
    setBanner(null);
    setAppliedFilter(query.size ? `?${query}` : "");
    setRevision((previous) => previous + 1);
  }

  async function openAction(type, stay) {
    setAction({ type, stay });
    setActionValue("");
    setBanner(null);
    if (type === "history") {
      setHistory(null);
      setBusy(true);
      try {
        setHistory(await request(`/stays/${stay.id}/history`));
      } catch (error) {
        setHistory([]);
        setBanner({ type: "err", text: error.message });
      } finally {
        setBusy(false);
      }
    }
  }

  function submitAction(event) {
    event.preventDefault();
    const { type, stay } = action;
    runMutation(async () => {
      const path = `/stays/${stay.id}/${type}`;
      if (type === "reschedule") {
        const result = await post(path, { newDate: actionValue });
        setAction({ type: "history", stay: result.stay });
        setHistory(result.history);
        setBanner({ type: "ok", text: `Đã đổi lịch đơn #${stay.id}. Phí lần này ${money.format(result.fee)}.` });
        return;
      }
      if (type === "complete") {
        const completed = await post(path, { loyaltyCode: actionValue.trim() });
        setBanner({
          type: "ok",
          text: `Đã hoàn tất đơn #${stay.id}. Giảm ${money.format(completed.discount)}, thực thu ${money.format(completed.finalAmount)}.`,
        });
      } else {
        await post(path);
        setBanner({ type: "ok", text: `Đã huỷ đơn #${stay.id}.` });
      }
      setAction(null);
    });
  }

  function loadReport(event) {
    event.preventDefault();
    setReport(null);
    setBanner(null);
    setReportQuery({ date: reportDate });
  }

  return (
    <main>
      <h1>PawCare - Quản lý lịch lưu trú thú cưng</h1>
      <div className="meta">Ngày hệ thống (TODAY): {today || "…"}</div>
      {banner && (
        <div className={`banner ${banner.type}`} role={banner.type === "err" ? "alert" : "status"}>
          {banner.text}
        </div>
      )}

      <section className="card">
        <h2>Tạo đơn lưu trú mới</h2>
        <form className="form-grid" onSubmit={createStay}>
          <label>
            Tên thú cưng
            <input value={form.petName} maxLength={100} required
              onChange={(event) => setForm({ ...form, petName: event.target.value })} />
          </label>
          <label>
            Tên chủ nuôi
            <input value={form.ownerName} maxLength={100} required
              onChange={(event) => setForm({ ...form, ownerName: event.target.value })} />
          </label>
          <label>
            Loại chuồng
            <select value={form.kennelType}
              onChange={(event) => setForm({ ...form, kennelType: event.target.value })}>
              <option value="SMALL">SMALL · 200.000 ₫/đêm</option>
              <option value="LARGE">LARGE · 250.000 ₫/đêm</option>
            </select>
          </label>
          <label>
            Ngày nhận chuồng
            <input type="date" value={form.checkInDate} min={today || undefined} required
              onChange={(event) => setForm({ ...form, checkInDate: event.target.value })} />
          </label>
          <label>
            Số đêm
            <input type="number" min="1" max="30" step="1" value={form.nights} required
              onChange={(event) => setForm({ ...form, nights: event.target.value })} />
          </label>
          <button type="submit" disabled={busy}>Đặt lịch</button>
        </form>
      </section>

      <section className="card">
        <h2>Danh sách đơn lưu trú</h2>
        <form className="filter-row" onSubmit={applyFilter}>
          <input aria-label="Tìm theo tên thú cưng" placeholder="Tìm theo tên thú cưng…"
            value={filter.petName} onChange={(event) => setFilter({ ...filter, petName: event.target.value })} />
          <select aria-label="Lọc theo trạng thái" value={filter.status}
            onChange={(event) => setFilter({ ...filter, status: event.target.value })}>
            <option value="">Tất cả trạng thái</option>
            <option value="BOOKED">BOOKED</option>
            <option value="CANCELLED">CANCELLED</option>
            <option value="COMPLETED">COMPLETED</option>
          </select>
          <button type="submit">Lọc</button>
        </form>
        <div className="table-scroll">
          <table>
            <thead>
              <tr>
                {["ID", "Thú cưng", "Chủ nuôi", "Chuồng", "Ngày nhận", "Số đêm", "Tổng tiền",
                  "Phí đổi", "Số lần đổi", "Trạng thái", "Thao tác"].map((label) => (
                  <th key={label} scope="col">{label}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {!stays?.length && (
                <tr><td colSpan="11">{stays ? "Không tìm thấy đơn." : "Đang tải danh sách…"}</td></tr>
              )}
              {stays?.map((stay) => (
                <tr key={stay.id}>
                  <td>{stay.id}</td>
                  <td>{stay.petName}</td>
                  <td>{stay.ownerName}</td>
                  <td>{stay.kennelType}</td>
                  <td>{stay.checkInDate}</td>
                  <td>{stay.nights}</td>
                  <td>{money.format(stay.totalPrice)}</td>
                  <td>{money.format(stay.totalFee)}</td>
                  <td>{stay.rescheduleCount}</td>
                  <td>{stay.status}</td>
                  <td>
                    <div className="row-actions">
                      {(stay.status === "BOOKED"
                        ? ["reschedule", "cancel", "complete", "history"]
                        : ["history"]
                      ).map((type) => (
                        <button key={type} type="button" className="secondary" disabled={busy}
                          aria-label={`${ACTION_LABELS[type]} #${stay.id} · ${stay.petName}`}
                          onClick={() => openAction(type, stay)}>{ACTION_LABELS[type]}</button>
                      ))}
                    </div>
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
        {action && (
          <section ref={actionPanel} className="action-panel" aria-label={ACTION_LABELS[action.type]}>
            <div className="action-heading">
              <h3>{ACTION_LABELS[action.type]} #{action.stay.id} · {action.stay.petName}</h3>
              <button className="secondary" type="button" disabled={busy}
                onClick={() => setAction(null)}>Đóng</button>
            </div>
            {action.type === "history" ? <RescheduleHistory entries={history} /> : (
              <form className="filter-row" onSubmit={submitAction}>
                {action.type === "reschedule" && (
                  <label>
                    Ngày nhận mới
                    <input type="date" value={actionValue} min={today || undefined} required
                      onChange={(event) => setActionValue(event.target.value)} />
                  </label>
                )}
                {action.type === "complete" && (
                  <label>
                    Mã ưu đãi (tuỳ chọn)
                    <input value={actionValue} onChange={(event) => setActionValue(event.target.value)} />
                  </label>
                )}
                {action.type === "cancel" && <span>Huỷ đặt chỗ của {action.stay.petName}?</span>}
                <button type="submit" disabled={busy}>Xác nhận {ACTION_LABELS[action.type].toLowerCase()}</button>
              </form>
            )}
          </section>
        )}
      </section>

      <section className="card">
        <h2>Báo cáo công suất và doanh thu theo ngày</h2>
        <form className="filter-row" onSubmit={loadReport}>
          <input type="date" aria-label="Ngày báo cáo" value={reportDate} required
            onChange={(event) => setReportDate(event.target.value)} />
          <button type="submit">Xem báo cáo</button>
        </form>
        {report && <DailyReport report={report} />}
      </section>
    </main>
  );
}

function RescheduleHistory({ entries }) {
  if (!entries) return <p>Đang tải lịch sử…</p>;
  if (!entries.length) return <p>Đơn chưa có lần đổi lịch nào.</p>;
  return (
    <div className="table-scroll">
      <table>
        <thead>
          <tr>
            <th scope="col">Ngày cũ</th><th scope="col">Ngày mới</th><th scope="col">Ngày báo trước</th>
            <th scope="col">Phí đổi</th><th scope="col">Ngày thực hiện</th>
          </tr>
        </thead>
        <tbody>
          {entries.map((entry) => (
            <tr key={`${entry.oldDate}-${entry.newDate}`}>
              <td>{entry.oldDate}</td><td>{entry.newDate}</td><td>{entry.daysBefore}</td>
              <td>{money.format(entry.fee)}</td><td>{entry.performedOn}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

function DailyReport({ report }) {
  const { date, small, large, revenue } = report;
  return (
    <div>
      <h3>Ngày {date}</h3>
      <table>
        <thead>
          <tr><th scope="col">Chuồng</th><th scope="col">Đã đặt</th><th scope="col">Còn trống</th><th scope="col">Tổng</th></tr>
        </thead>
        <tbody>
          <tr><th scope="row">SMALL</th><td>{small.used}</td><td>{small.remaining}</td><td>{small.total}</td></tr>
          <tr><th scope="row">LARGE</th><td>{large.used}</td><td>{large.remaining}</td><td>{large.total}</td></tr>
        </tbody>
      </table>
      <dl className="revenue">
        <div><dt>Đơn hoàn tất</dt><dd>{revenue.completedCount}</dd></div>
        <div><dt>Doanh thu gốc</dt><dd>{money.format(revenue.baseRevenue)}</dd></div>
        <div><dt>Phí đổi lịch</dt><dd>{money.format(revenue.totalFees)}</dd></div>
        <div><dt>Giảm giá</dt><dd>{money.format(revenue.totalDiscount)}</dd></div>
        <div><dt>Thực thu</dt><dd>{money.format(revenue.netRevenue)}</dd></div>
      </dl>
    </div>
  );
}
