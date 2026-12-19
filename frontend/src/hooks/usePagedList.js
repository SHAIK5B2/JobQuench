import { useState } from 'react';
import useFetch from './useFetch';
import useDebounce from './useDebounce';

/**
 * Server-side paging/sorting/filtering. `filters` is a plain object of query parameters; empty values are dropped.
 * Returns the fetch state plus page/size/sort controls.
 */
export default function usePagedList(url, filters = {}, { size: initialSize = 10, sort: initialSort } = {}) {
  const [page, setPage] = useState(0);
  const [size, setSize] = useState(initialSize);
  const [sort, setSort] = useState(initialSort);
  const debounced = useDebounce(JSON.stringify(filters), 350);
  const clean = {};
  Object.entries(JSON.parse(debounced)).forEach(([k, v]) => { if (v !== '' && v !== null && v !== undefined && v !== false) clean[k] = v; });
  const params = { ...clean, page, size, ...(sort ? { sort } : {}) };
  const state = useFetch(url, params);
  const toggleSort = (field) => {
    setPage(0);
    setSort((s) => (s === `${field},asc` ? `${field},desc` : `${field},asc`));
  };
  // reset to first page when filters change
  const [lastFilters, setLastFilters] = useState(debounced);
  if (lastFilters !== debounced) { setLastFilters(debounced); setPage(0); }
  return { ...state, page, setPage, size, setSize, sort, toggleSort };
}
