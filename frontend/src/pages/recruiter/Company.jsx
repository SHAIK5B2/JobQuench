import { useEffect, useRef, useState } from 'react';
import api, { errorMessage, fieldErrors } from '../../api/client';
import { Async, Card, DataTable, PageHeader, StatusBadge, SubmitButton, TextArea, TextField } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';

export default function Company() {
  const toast = useToast();
  const state = useFetch('/companies/my');
  const recruiters = useFetch(state.data ? `/companies/${state.data.id}/recruiters` : null, null, { enabled: !!state.data });
  const [form, setForm] = useState(null);
  const [errors, setErrors] = useState({});
  const [busy, setBusy] = useState(false);
  const file = useRef(null);

  useEffect(() => {
    if (state.data) {
      const c = state.data;
      setForm({ name: c.name || '', description: c.description || '', industry: c.industry || '', website: c.website || '', location: c.location || '', companyEmail: c.companyEmail || '', contactPerson: c.contactPerson || '' });
    }
  }, [state.data]);
  const set = (k) => (v) => setForm((f) => ({ ...f, [k]: v }));

  const save = async (e) => {
    e.preventDefault();
    const er = {};
    if (!form.name.trim()) er.name = 'Company name is required';
    if (form.website && !/^https?:\/\/\S+$/.test(form.website)) er.website = 'Website must start with http:// or https://';
    if (form.companyEmail && !/^\S+@\S+\.\S+$/.test(form.companyEmail)) er.companyEmail = 'Enter a valid email';
    setErrors(er);
    if (Object.keys(er).length) return;
    setBusy(true);
    try {
      await api.put(`/companies/${state.data.id}`, Object.fromEntries(Object.entries(form).map(([k, v]) => [k, typeof v === 'string' && !v.trim() ? null : v])));
      toast.success('Company profile saved');
      state.reload();
    } catch (err) { setErrors(fieldErrors(err)); toast.error(errorMessage(err)); } finally { setBusy(false); }
  };

  const upload = async (e) => {
    const f = e.target.files?.[0];
    if (!f) return;
    const fd = new FormData();
    fd.append('file', f);
    try { await api.post(`/companies/${state.data.id}/logo`, fd); toast.success('Logo updated'); state.reload(); } catch (err) { toast.error(errorMessage(err)); }
    e.target.value = '';
  };

  return (
    <>
      <PageHeader title="Company Profile" subtitle="Details students and the placement office see." />
      <Async state={state}>
        {(c) => (
          <div className="row g-4">
            <div className="col-lg-8">
              <Card title="Details" actions={<StatusBadge status={c.status} />}>
                {c.status === 'PENDING' && <div className="alert alert-warning small">Awaiting verification by the placement office.</div>}
                {c.status === 'REJECTED' && <div className="alert alert-danger small">Rejected{c.verificationRemarks ? `: ${c.verificationRemarks}` : '.'}</div>}
                {form && (
                  <form onSubmit={save}>
                    <TextField label="Company name" required value={form.name} error={errors.name} onChange={set('name')} />
                    <TextArea label="Description" value={form.description} onChange={set('description')} />
                    <div className="row">
                      <TextField className="col-md-6" label="Industry" value={form.industry} onChange={set('industry')} />
                      <TextField className="col-md-6" label="Location" value={form.location} onChange={set('location')} />
                      <TextField className="col-md-6" label="Website" value={form.website} error={errors.website} placeholder="https://" onChange={set('website')} />
                      <TextField className="col-md-6" label="Company email" type="email" value={form.companyEmail} error={errors.companyEmail} onChange={set('companyEmail')} />
                      <TextField className="col-md-6" label="Contact person" value={form.contactPerson} onChange={set('contactPerson')} />
                    </div>
                    <SubmitButton busy={busy}>Save changes</SubmitButton>
                  </form>
                )}
              </Card>
            </div>
            <div className="col-lg-4">
              <Card title="Logo" className="mb-3">
                {c.logoUrl ? <img src={`${c.logoUrl}?t=${Date.now()}`} alt="Company logo" className="img-fluid mb-3" style={{ maxHeight: 120 }} /> : <p className="text-muted">No logo uploaded.</p>}
                <input ref={file} type="file" accept=".png,.jpg,.jpeg" hidden onChange={upload} />
                <button className="btn btn-outline-primary btn-sm" onClick={() => file.current.click()}>Upload logo</button>
              </Card>
              <Card title="Recruiters">
                <Async state={recruiters}>
                  {(rows) => <DataTable rows={rows} emptyTitle="No recruiters" columns={[{ key: 'fullName', label: 'Name' }, { key: 'email', label: 'Email' }]} />}
                </Async>
              </Card>
            </div>
          </div>
        )}
      </Async>
    </>
  );
}
