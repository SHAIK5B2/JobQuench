import { useState } from 'react';
import api, { errorMessage, fieldErrors } from '../../api/client';
import { Async, Card, DataTable, PageHeader, SelectField, SubmitButton, TextArea, TextField } from '../../components/ui';
import { useToast } from '../../context/ToastContext';
import useFetch from '../../hooks/useFetch';
import { fmtDateTime } from '../../utils/format';

const CATEGORIES = ['Placement process', 'Portal usability', 'Training and courses', 'Recruiters and companies', 'Suggestion', 'Other'];
const EMPTY = { category: CATEGORIES[0], subject: '', message: '', rating: '' };

export default function Feedback() {
  const toast = useToast();
  const history = useFetch('/feedback/my');
  const [form, setForm] = useState(EMPTY);
  const [errors, setErrors] = useState({});
  const [busy, setBusy] = useState(false);
  const set = (k) => (v) => setForm((f) => ({ ...f, [k]: v }));

  const submit = async (e) => {
    e.preventDefault();
    const er = {};
    if (!form.subject.trim()) er.subject = 'Subject is required';
    if (!form.message.trim()) er.message = 'Message is required';
    setErrors(er);
    if (Object.keys(er).length) return;
    setBusy(true);
    try {
      await api.post('/feedback', { ...form, rating: form.rating ? Number(form.rating) : null });
      toast.success('Thank you for your feedback');
      setForm(EMPTY);
      history.reload();
    } catch (err) { setErrors(fieldErrors(err)); toast.error(errorMessage(err)); } finally { setBusy(false); }
  };

  return (
    <>
      <PageHeader title="Feedback" subtitle="Tell the placement cell what is working and what is not." />
      <div className="row g-4">
        <div className="col-lg-5">
          <Card title="Send feedback">
            <form onSubmit={submit}>
              <SelectField label="Category" value={form.category} options={CATEGORIES.map((c) => ({ value: c, label: c }))} onChange={set('category')} />
              <TextField label="Subject" required value={form.subject} maxLength={200} error={errors.subject} onChange={set('subject')} />
              <TextArea label="Message" required rows={5} value={form.message} maxLength={2000} error={errors.message} onChange={set('message')} />
              <SelectField label="Rating (optional)" value={form.rating} placeholder="No rating" options={[1, 2, 3, 4, 5].map((n) => ({ value: n, label: `${n} / 5` }))} onChange={set('rating')} />
              <SubmitButton busy={busy}>Submit</SubmitButton>
            </form>
          </Card>
        </div>
        <div className="col-lg-7">
          <Card title="Your previous feedback">
            <Async state={history}>
              {(rows) => <DataTable rows={rows} emptyTitle="No feedback sent yet" columns={[
                { key: 'subject', label: 'Subject' }, { key: 'category', label: 'Category' },
                { key: 'rating', label: 'Rating', render: (r) => (r.rating ? `${r.rating}/5` : '-') },
                { key: 'createdAt', label: 'Sent', render: (r) => fmtDateTime(r.createdAt) },
              ]} />}
            </Async>
          </Card>
        </div>
      </div>
    </>
  );
}
