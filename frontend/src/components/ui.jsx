import { useEffect, useId, useRef } from 'react';
import { Link } from 'react-router-dom';
import { pretty } from '../utils/format';

/* ------------------------------------------------------------------ page chrome */

export function PageHeader({ title, subtitle, actions }) {
  return (
    <header className="page-head">
      <div>
        <h1 className="page-title">{title}</h1>
        {subtitle && <p className="page-sub">{subtitle}</p>}
      </div>
      {actions && <div className="page-actions">{actions}</div>}
    </header>
  );
}

/** A heat-coloured indeterminate line: the same line that fills as an application progresses. */
export function Loader({ text = 'Loading...' }) {
  return (
    <div className="loader" role="status">
      <span className="loader-line" aria-hidden="true" />
      <span>{text}</span>
    </div>
  );
}

export function Skeleton({ h = 16, w = '100%', className = '', style }) {
  return <span className={`skel ${className}`} style={{ height: h, width: w, ...style }} aria-hidden="true" />;
}

export function ErrorState({ message, onRetry }) {
  return (
    <div className="error-state" role="alert">
      <span><i className="bi bi-exclamation-octagon me-2" aria-hidden="true" />{message || 'Something went wrong.'}</span>
      {onRetry && <button className="btn btn-sm btn-outline-danger" onClick={onRetry}>Retry</button>}
    </div>
  );
}

export function EmptyState({ icon = 'inbox', title = 'Nothing here yet', text, action }) {
  return (
    <div className="empty-state">
      <div className="ico" aria-hidden="true"><i className={`bi bi-${icon}`} /></div>
      <h2>{title}</h2>
      {text && <p>{text}</p>}
      {action}
    </div>
  );
}

/** Shows loader / error / content for a useFetch result. Pass `skeleton` to replace the loader on the first load. */
export function Async({ state, children, empty, skeleton }) {
  if (state.loading && !state.data) return skeleton || <Loader />;
  if (state.error) return <ErrorState message={state.error} onRetry={state.reload} />;
  if (!state.data) return null;
  if (empty && empty(state.data)) return null;
  return children(state.data);
}

/* ------------------------------------------------------------------ figures */

/** A row of figures that reads as one instrument cluster rather than separate cards. */
export function StatStrip({ children }) {
  return <div className="stat-strip">{children}</div>;
}

/** color: primary | success | info | warning | danger | purple. It only tints the small marker beside the label. */
export function StatCard({ label, value, color = 'primary', to, hint }) {
  const inner = (
    <>
      <div className="stat-label"><span className="stat-dot" aria-hidden="true" />{label}</div>
      <div className="stat-value">{value ?? '-'}</div>
      {hint && <div className="stat-hint">{hint}</div>}
      {to && <i className="bi bi-arrow-up-right stat-go" aria-hidden="true" />}
    </>
  );
  const cls = `stat tone-${color}`;
  return to ? <Link to={to} className={cls}>{inner}</Link> : <div className={cls}>{inner}</div>;
}

/* ------------------------------------------------------------------ status */

const TONES = {
  good: ['ACTIVE', 'APPROVED', 'VERIFIED', 'OPEN', 'ACCEPTED', 'SELECTED', 'PLACED', 'COMPLETED', 'PASSED', 'PUBLISHED', 'JOINED', 'OFFERED'],
  wait: ['PENDING', 'PENDING_APPROVAL', 'UNDER_REVIEW'],
  prog: ['SCHEDULED', 'RESCHEDULED', 'APPLIED', 'INTERVIEW_SCHEDULED', 'IN_PROGRESS', 'REGISTERED', 'SHORTLISTED'],
  bad: ['REJECTED', 'DECLINED', 'CANCELLED', 'FAILED', 'SUSPENDED'],
  idle: ['DRAFT', 'INACTIVE', 'CLOSED', 'WITHDRAWN', 'EXPIRED'],
};
const TONE_OF = Object.fromEntries(Object.entries(TONES).flatMap(([tone, list]) => list.map((s) => [s, tone])));
export const statusTone = (status) => TONE_OF[status] || 'idle';
const TONE_ICON = { good: 'check-circle-fill', wait: 'clock-fill', bad: 'x-circle-fill' };

/** tone: good | wait | prog | bad | idle. Each tone also carries an icon or dot, so colour is never the only signal. */
export function Pill({ tone = 'idle', children, className = '' }) {
  return (
    <span className={`pill pill-${tone} ${className}`}>
      {TONE_ICON[tone] ? <i className={`bi bi-${TONE_ICON[tone]}`} aria-hidden="true" /> : <span className="dot" aria-hidden="true" />}
      {children}
    </span>
  );
}

export function StatusBadge({ status }) {
  if (!status) return <span className="text-muted">-</span>;
  return <Pill tone={statusTone(status)}>{pretty(status)}</Pill>;
}

export function Chip({ icon, skill, children, className = '' }) {
  return <span className={`chip ${skill ? 'is-skill' : ''} ${className}`}>{icon && <i className={`bi bi-${icon}`} aria-hidden="true" />}{children}</span>;
}

/** A single ratio against a limit. tone: good | wait | bad | idle (omit for the brand colour). */
export function Meter({ value, tone, large, label }) {
  const v = Math.max(0, Math.min(100, Number(value) || 0));
  return (
    <div className={`meter ${tone ? `m-${tone}` : ''} ${large ? 'm-lg' : ''}`} role="progressbar" aria-valuemin={0} aria-valuemax={100} aria-valuenow={Math.round(v)} aria-label={label}>
      <span style={{ width: `${v}%` }} />
    </div>
  );
}

/** Small two-or-more way switch, used for chart/table views. */
export function Segmented({ value, onChange, options, label }) {
  return (
    <div className="segmented" role="group" aria-label={label}>
      {options.map((o) => (
        <button key={o.value} type="button" aria-pressed={value === o.value} onClick={() => onChange(o.value)}>{o.label}</button>
      ))}
    </div>
  );
}

/* ------------------------------------------------------------------ modal */

let openModals = 0;
const FOCUSABLE = 'a[href],button:not([disabled]),input:not([disabled]):not([type=hidden]),select:not([disabled]),textarea:not([disabled]),[tabindex]:not([tabindex="-1"])';

export function Modal({ show, title, onClose, children, footer, size }) {
  const dialogRef = useRef(null);
  const closeRef = useRef(onClose);
  closeRef.current = onClose;
  const titleId = useId();

  useEffect(() => {
    if (!show) return undefined;
    const previous = document.activeElement;
    openModals += 1;
    document.body.classList.add('modal-open');
    const onKey = (e) => {
      if (e.key === 'Escape') { closeRef.current?.(); return; }
      if (e.key !== 'Tab' || !dialogRef.current) return;
      const items = dialogRef.current.querySelectorAll(FOCUSABLE);
      if (!items.length) return;
      const first = items[0];
      const last = items[items.length - 1];
      if (e.shiftKey && document.activeElement === first) { e.preventDefault(); last.focus(); }
      else if (!e.shiftKey && document.activeElement === last) { e.preventDefault(); first.focus(); }
    };
    document.addEventListener('keydown', onKey);
    const t = setTimeout(() => {
      const field = dialogRef.current?.querySelector('.modal-body input:not([type=hidden]):not([disabled]), .modal-body textarea, .modal-body select');
      (field || dialogRef.current)?.focus?.();
    }, 0);
    return () => {
      clearTimeout(t);
      document.removeEventListener('keydown', onKey);
      openModals = Math.max(0, openModals - 1);
      if (openModals === 0) document.body.classList.remove('modal-open');
      if (previous && typeof previous.focus === 'function') previous.focus();
    };
  }, [show]);

  if (!show) return null;
  return (
    <div className="modal d-block" role="dialog" aria-modal="true" aria-labelledby={titleId} onMouseDown={(e) => { if (e.target === e.currentTarget) onClose?.(); }}>
      <div className={`modal-dialog modal-dialog-scrollable modal-dialog-centered ${size ? `modal-${size}` : ''}`}>
        <div className="modal-content" ref={dialogRef} tabIndex={-1}>
          <div className="modal-header">
            <h2 className="modal-title h5" id={titleId}>{title}</h2>
            <button type="button" className="btn-close" aria-label="Close" onClick={onClose} />
          </div>
          <div className="modal-body">{children}</div>
          {footer && <div className="modal-footer">{footer}</div>}
        </div>
      </div>
    </div>
  );
}

export function ConfirmModal({ show, title = 'Please confirm', message, confirmText = 'Confirm', danger, busy, onConfirm, onCancel }) {
  return (
    <Modal
      show={show}
      title={title}
      onClose={onCancel}
      footer={(
        <>
          <button className="btn btn-outline-secondary" onClick={onCancel} disabled={busy}>Cancel</button>
          <button className={`btn btn-${danger ? 'danger' : 'primary'}`} onClick={onConfirm} disabled={busy}>
            {busy && <span className="spinner-border spinner-border-sm me-2" />}{confirmText}
          </button>
        </>
      )}
    >
      <p className="mb-0">{message}</p>
    </Modal>
  );
}

/* ------------------------------------------------------------------ forms */

export function FormField({ label, error, required, help, children, className = '', htmlFor }) {
  // Callers can set their own bottom margin (mb-0 in a toolbar); otherwise fields get the standard gap.
  const spacing = /(^|\s)mb-\d(\s|$)/.test(className) ? '' : 'mb-3 ';
  return (
    <div className={`${spacing}${className}`}>
      {label && <label className="form-label" htmlFor={htmlFor}>{label}{required && <span className="req" aria-hidden="true"> *</span>}</label>}
      {children}
      {help && !error && <div className="form-text" id={htmlFor ? `${htmlFor}-help` : undefined}>{help}</div>}
      {error && <div className="invalid-feedback d-block" id={htmlFor ? `${htmlFor}-error` : undefined}>{error}</div>}
    </div>
  );
}

/** Wires a label, help text and error message to the control with matching ids, so screen readers announce them. */
function useFieldIds(id, error, help) {
  const auto = useId();
  const fieldId = id || auto;
  const describedBy = error ? `${fieldId}-error` : help ? `${fieldId}-help` : undefined;
  return { fieldId, describedBy };
}

export function TextField({ label, error, required, help, className, onChange, id, ...rest }) {
  const { fieldId, describedBy } = useFieldIds(id, error, help);
  return (
    <FormField label={label} error={error} required={required} help={help} className={className} htmlFor={fieldId}>
      <input id={fieldId} className={`form-control ${error ? 'is-invalid' : ''}`} aria-invalid={error ? true : undefined} aria-describedby={describedBy}
        onChange={(e) => onChange?.(e.target.value, e)} required={required} {...rest} />
    </FormField>
  );
}

export function TextArea({ label, error, required, help, className, onChange, rows = 3, id, ...rest }) {
  const { fieldId, describedBy } = useFieldIds(id, error, help);
  return (
    <FormField label={label} error={error} required={required} help={help} className={className} htmlFor={fieldId}>
      <textarea id={fieldId} className={`form-control ${error ? 'is-invalid' : ''}`} rows={rows} aria-invalid={error ? true : undefined} aria-describedby={describedBy}
        onChange={(e) => onChange?.(e.target.value, e)} required={required} {...rest} />
    </FormField>
  );
}

/** options: [{value,label}] or plain strings. */
export function SelectField({ label, error, required, help, className, options = [], placeholder, onChange, id, ...rest }) {
  const { fieldId, describedBy } = useFieldIds(id, error, help);
  return (
    <FormField label={label} error={error} required={required} help={help} className={className} htmlFor={fieldId}>
      <select id={fieldId} className={`form-select ${error ? 'is-invalid' : ''}`} aria-invalid={error ? true : undefined} aria-describedby={describedBy}
        onChange={(e) => onChange?.(e.target.value, e)} required={required} {...rest}>
        {placeholder !== undefined && <option value="">{placeholder}</option>}
        {options.map((o) => {
          const opt = typeof o === 'object' ? o : { value: o, label: pretty(o) };
          return <option key={opt.value} value={opt.value}>{opt.label}</option>;
        })}
      </select>
    </FormField>
  );
}

export function SearchInput({ value, onChange, placeholder = 'Search...' }) {
  return (
    <div className="input-group search-input">
      <span className="input-group-text"><i className="bi bi-search" aria-hidden="true" /></span>
      <input type="search" className="form-control" value={value} placeholder={placeholder} aria-label={placeholder} onChange={(e) => onChange(e.target.value)} />
    </div>
  );
}

export function SubmitButton({ busy, children, className = 'btn-primary', ...rest }) {
  return (
    <button type="submit" className={`btn ${className}`} disabled={busy} {...rest}>
      {busy && <span className="spinner-border spinner-border-sm me-2" />}{children}
    </button>
  );
}

/* ------------------------------------------------------------------ lists and tables */

export function Pagination({ page, totalPages, totalElements, size, onPage, onSize }) {
  if (!totalElements) return null;
  const pages = [];
  const start = Math.max(0, Math.min(page - 2, totalPages - 5));
  for (let i = start; i < Math.min(totalPages, start + 5); i++) pages.push(i);
  return (
    <div className="d-flex flex-wrap justify-content-between align-items-center gap-2 mt-3">
      <div className="text-muted small">
        Showing {page * size + 1}-{Math.min((page + 1) * size, totalElements)} of {totalElements}
      </div>
      <div className="d-flex align-items-center gap-2">
        {onSize && (
          <select className="form-select form-select-sm w-auto" value={size} onChange={(e) => onSize(Number(e.target.value))} aria-label="Rows per page">
            {[5, 10, 20, 50].map((n) => <option key={n} value={n}>{n} / page</option>)}
          </select>
        )}
        <nav aria-label="Pagination">
          <ul className="pagination pagination-sm mb-0">
            <li className={`page-item ${page === 0 ? 'disabled' : ''}`}><button className="page-link" onClick={() => onPage(page - 1)} disabled={page === 0}>Prev</button></li>
            {pages.map((p) => (
              <li key={p} className={`page-item ${p === page ? 'active' : ''}`}>
                <button className="page-link" aria-current={p === page ? 'page' : undefined} onClick={() => onPage(p)}>{p + 1}</button>
              </li>
            ))}
            <li className={`page-item ${page >= totalPages - 1 ? 'disabled' : ''}`}><button className="page-link" onClick={() => onPage(page + 1)} disabled={page >= totalPages - 1}>Next</button></li>
          </ul>
        </nav>
      </div>
    </div>
  );
}

/**
 * Table with optional sortable headers.
 * columns: [{ key, label, sortKey?, render?(row), className? }]; a column with sortKey is clickable when onSort is given.
 */
export function DataTable({ columns, rows, sort, onSort, rowKey = 'id', emptyTitle = 'No records found', emptyText, onRowClick }) {
  if (!rows || rows.length === 0) return <EmptyState title={emptyTitle} text={emptyText} />;
  const [sortField, sortDir] = (sort || '').split(',');
  const activate = (fn) => (e) => { if (e.key === 'Enter' || e.key === ' ') { e.preventDefault(); fn(); } };
  return (
    <div className="table-responsive">
      <table className="table table-hover align-middle data-table mb-0">
        <thead className="table-light">
          <tr>
            {columns.map((c) => {
              const sortable = onSort && c.sortKey;
              const active = sortable && sortField === c.sortKey;
              return (
                <th
                  key={c.key}
                  className={`${c.className || ''} ${sortable ? 'sortable' : ''}`}
                  onClick={sortable ? () => onSort(c.sortKey) : undefined}
                  onKeyDown={sortable ? activate(() => onSort(c.sortKey)) : undefined}
                  tabIndex={sortable ? 0 : undefined}
                  aria-sort={active ? (sortDir === 'asc' ? 'ascending' : 'descending') : undefined}
                  scope="col"
                >
                  {c.label}
                  {active && <i className={`bi ms-1 bi-caret-${sortDir === 'asc' ? 'up' : 'down'}-fill`} aria-hidden="true" />}
                </th>
              );
            })}
          </tr>
        </thead>
        <tbody>
          {rows.map((row, i) => (
            <tr
              key={row[rowKey] ?? i}
              onClick={onRowClick ? () => onRowClick(row) : undefined}
              onKeyDown={onRowClick ? activate(() => onRowClick(row)) : undefined}
              tabIndex={onRowClick ? 0 : undefined}
              className={onRowClick ? 'clickable' : ''}
            >
              {columns.map((c) => <td key={c.key} className={c.className}>{c.render ? c.render(row) : (row[c.key] ?? '-')}</td>)}
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

/** Table + loading/error + pagination for the result of usePagedList. The previous rows stay visible, dimmed, while a reload runs. */
export function PagedTable({ list, columns, emptyTitle, emptyText, onRowClick }) {
  if (list.loading && !list.data) return <Loader />;
  if (list.error) return <ErrorState message={list.error} onRetry={list.reload} />;
  const d = list.data;
  return (
    <div className={`viz-frame ${list.loading ? 'is-stale' : ''}`}>
      <DataTable columns={columns} rows={d?.content} sort={list.sort} onSort={list.toggleSort} emptyTitle={emptyTitle} emptyText={emptyText} onRowClick={onRowClick} />
      {d && (
        <Pagination page={d.page} totalPages={d.totalPages} totalElements={d.totalElements} size={d.size} onPage={list.setPage} onSize={list.setSize} />
      )}
    </div>
  );
}

export function Card({ title, actions, children, className = '', bodyClassName = '' }) {
  return (
    <div className={`card ${className}`}>
      {(title || actions) && (
        <div className="card-header d-flex justify-content-between align-items-center gap-2">
          <h2 className="h6 mb-0">{title}</h2>
          {actions}
        </div>
      )}
      <div className={`card-body ${bodyClassName}`}>{children}</div>
    </div>
  );
}
