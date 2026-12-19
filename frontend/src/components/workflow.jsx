import { useState } from 'react';
import api, { errorMessage, fieldErrors } from '../api/client';
import { useToast } from '../context/ToastContext';
import { TRANSITIONS } from '../utils/transitions';
import { pretty } from '../utils/format';
import { Modal, SelectField, SubmitButton, TextArea, TextField } from './ui';

/** Moves an application to a new status; only transitions allowed by the workflow are offered. */
export function StatusModal({ application, onClose, onDone }) {
  const toast = useToast();
  const options = application ? TRANSITIONS[application.status] || [] : [];
  const [status, setStatus] = useState('');
  const [remarks, setRemarks] = useState('');
  const [busy, setBusy] = useState(false);

  const submit = async (e) => {
    e.preventDefault();
    if (!status) return;
    setBusy(true);
    try {
      await api.put(`/applications/${application.id}/status`, { status, remarks: remarks.trim() || null });
      toast.success(`Status changed to ${pretty(status)}`);
      onDone?.();
      onClose();
    } catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); }
  };

  return (
    <Modal show={!!application} title={application ? `Update status - ${application.studentName}` : ''} onClose={onClose}>
      {application && (options.length === 0 ? (
        <p className="mb-0">No further status changes are possible from <strong>{pretty(application.status)}</strong>.</p>
      ) : (
        <form onSubmit={submit}>
          <p className="small text-muted">Current status: <strong>{pretty(application.status)}</strong></p>
          <SelectField label="New status" required value={status} placeholder="Select..." options={options} onChange={setStatus} />
          <TextArea label="Remarks (sent to the student)" value={remarks} maxLength={500} onChange={setRemarks} />
          <div className="text-end"><SubmitButton busy={busy} disabled={!status}>Update</SubmitButton></div>
        </form>
      ))}
    </Modal>
  );
}

const EMPTY = { roundName: '', interviewDate: '', startTime: '', endTime: '', location: '', meetingLink: '', interviewer: '' };

/** Schedules (when `interview` is absent, needs `applicationId`) or reschedules an interview. */
export function InterviewModal({ show, applicationId, interview, onClose, onDone }) {
  const toast = useToast();
  const editing = !!interview;
  const [form, setForm] = useState(EMPTY);
  const [errors, setErrors] = useState({});
  const [busy, setBusy] = useState(false);
  const [loadedFor, setLoadedFor] = useState(null);
  const key = show ? (interview?.id ?? `new-${applicationId}`) : null;
  if (key !== loadedFor) {
    setLoadedFor(key);
    setErrors({});
    setForm(interview ? {
      roundName: interview.roundName || '', interviewDate: interview.interviewDate || '', startTime: (interview.startTime || '').slice(0, 5),
      endTime: (interview.endTime || '').slice(0, 5), location: interview.location || '', meetingLink: interview.meetingLink || '', interviewer: interview.interviewer || '',
    } : EMPTY);
  }
  const set = (k) => (v) => setForm((f) => ({ ...f, [k]: v }));

  const submit = async (e) => {
    e.preventDefault();
    const er = {};
    if (!form.roundName.trim()) er.roundName = 'Round name is required';
    if (!form.interviewDate) er.interviewDate = 'Date is required';
    if (!form.startTime) er.startTime = 'Start time is required';
    if (!form.endTime) er.endTime = 'End time is required';
    if (form.startTime && form.endTime && form.endTime <= form.startTime) er.endTime = 'End time must be after the start time';
    if (form.interviewDate && form.startTime && new Date(`${form.interviewDate}T${form.startTime}`) < new Date()) er.interviewDate = 'The interview must be in the future';
    if (!form.location.trim() && !form.meetingLink.trim()) er.location = 'Give a venue or a meeting link';
    setErrors(er);
    if (Object.keys(er).length) return;
    const body = {
      roundName: form.roundName.trim(), interviewDate: form.interviewDate, startTime: `${form.startTime}:00`, endTime: `${form.endTime}:00`,
      location: form.location.trim() || null, meetingLink: form.meetingLink.trim() || null, interviewer: form.interviewer.trim() || null,
    };
    setBusy(true);
    try {
      if (editing) await api.put(`/interviews/${interview.id}`, body);
      else await api.post('/interviews', { ...body, applicationId });
      toast.success(editing ? 'Interview rescheduled' : 'Interview scheduled');
      onDone?.();
      onClose();
    } catch (err) { setErrors(fieldErrors(err)); toast.error(errorMessage(err)); } finally { setBusy(false); }
  };

  return (
    <Modal show={show} title={editing ? 'Reschedule interview' : 'Schedule interview'} onClose={onClose}>
      <form onSubmit={submit}>
        <TextField label="Round" required value={form.roundName} error={errors.roundName} maxLength={100} placeholder="Technical round 1" onChange={set('roundName')} />
        <div className="row">
          <TextField className="col-md-4" label="Date" type="date" required value={form.interviewDate} error={errors.interviewDate} onChange={set('interviewDate')} />
          <TextField className="col-md-4" label="Start" type="time" required value={form.startTime} error={errors.startTime} onChange={set('startTime')} />
          <TextField className="col-md-4" label="End" type="time" required value={form.endTime} error={errors.endTime} onChange={set('endTime')} />
        </div>
        <TextField label="Venue" value={form.location} error={errors.location} maxLength={200} onChange={set('location')} />
        <TextField label="Meeting link" type="url" value={form.meetingLink} error={errors.meetingLink} placeholder="https://" onChange={set('meetingLink')} />
        <TextField label="Interviewer" value={form.interviewer} error={errors.interviewer} maxLength={120} onChange={set('interviewer')} />
        <div className="text-end"><SubmitButton busy={busy}>{editing ? 'Reschedule' : 'Schedule'}</SubmitButton></div>
      </form>
    </Modal>
  );
}

/** Records the result and feedback of a completed interview. */
export function ResultModal({ interview, onClose, onDone }) {
  const toast = useToast();
  const [result, setResult] = useState('PASSED');
  const [feedback, setFeedback] = useState('');
  const [busy, setBusy] = useState(false);
  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    try {
      await api.post(`/interviews/${interview.id}/result`, { result, feedback: feedback.trim() || null });
      toast.success('Result recorded');
      onDone?.();
      onClose();
    } catch (err) { toast.error(errorMessage(err)); } finally { setBusy(false); }
  };
  return (
    <Modal show={!!interview} title="Record interview result" onClose={onClose}>
      <form onSubmit={submit}>
        <SelectField label="Result" value={result} options={['PASSED', 'FAILED', 'NO_SHOW', 'PENDING']} onChange={setResult} />
        <TextArea label="Feedback" value={feedback} maxLength={2000} onChange={setFeedback} />
        <div className="text-end"><SubmitButton busy={busy}>Save</SubmitButton></div>
      </form>
    </Modal>
  );
}
