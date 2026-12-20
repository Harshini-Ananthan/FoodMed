const paths = {
  dashboard: 'm3 10 9-7 9 7v9a2 2 0 0 1-2 2h-4v-7H9v7H5a2 2 0 0 1-2-2z',
  heart: 'M20.8 8.5c0 4.2-8.8 9.5-8.8 9.5s-8.8-5.3-8.8-9.5A4.5 4.5 0 0 1 12 7a4.5 4.5 0 0 1 8.8 1.5Z',
  logout: 'M10 4H5a1 1 0 0 0-1 1v14a1 1 0 0 0 1 1h5m4-13 5 5-5 5m-5-5h10',
  user: 'M8 8a4 4 0 1 0 8 0 4 4 0 0 0-8 0ZM4 21a8 6 0 0 1 16 0',
  shield: 'M12 22s7-3.5 7-10V5l-7-3-7 3v7c0 6.5 7 10 7 10Zm-3-10 2 2 4-4',
  arrow: 'M4 12h15m-6-6 6 6-6 6',
  list: 'M9 6h11M9 12h11M9 18h11M4 6h.01M4 12h.01M4 18h.01',
  mail: 'M3 5h18v14H3zM3 6l9 7 9-7',
  lock: 'M7 10V7a5 5 0 0 1 10 0v3M5 10h14v11H5zm7 4v3',
  eye: 'M2 12s3.5-6 10-6 10 6 10 6-3.5 6-10 6-10-6-10-6Zm13 0a3 3 0 1 0-6 0 3 3 0 0 0 6 0Z',
  eyeOff: 'M3 3l18 18M9 6.5a12 12 0 0 1 3-.5c6.5 0 10 6 10 6a16 16 0 0 1-3 3.3M6.3 7.7A16 16 0 0 0 2 12s3.5 6 10 6a11 11 0 0 0 3.8-.7',
  login: 'M13 4h6a1 1 0 0 1 1 1v14a1 1 0 0 1-1 1h-6M3 12h12m-4-4 4 4-4 4',
  userPlus: 'M6 8a4 4 0 1 0 8 0 4 4 0 0 0-8 0ZM2 21a8 6 0 0 1 14-4m3-5v8m-4-4h8',
  scan: 'M3 9V3h6m6 0h6v6m0 6v6h-6m-6 0H3v-6m0-3h18',
  search: 'M15.5 15.5 21 21M18 10a8 8 0 1 1-16 0 8 8 0 0 1 16 0Z',
  pulse: 'M21 8.5C21 13 12 19 12 19S3 13 3 8.5C3 4 9 3 12 7c3-4 9-3 9 1.5ZM5 11h4l1.5-3 2 6 1.5-3h5',
}

export default function Icon({ name, className }) {
  return (
    <svg className={className} width="20" height="20" viewBox="0 0 24 24" fill="none"
      stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      <path d={paths[name]} />
    </svg>
  )
}
