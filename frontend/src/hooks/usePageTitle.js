import { useEffect } from 'react';

const BASE = 'JobQuench';

/** Sets the browser tab title: "Find jobs - JobQuench". With no title the tab shows the product name. */
export default function usePageTitle(title) {
  useEffect(() => {
    document.title = title ? `${title} - ${BASE}` : `${BASE} - Campus Placement Portal`;
  }, [title]);
}
