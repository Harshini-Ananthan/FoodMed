export default function Pagination({ data, onPage, label }) {
  if (!data || data.totalPages < 2) return null

  return (
    <nav className="pagination" aria-label={label}>
      <button className="button secondary" disabled={data.page === 0} onClick={() => onPage(data.page - 1)}>Previous</button>
      <span>Page {data.page + 1} of {data.totalPages}</span>
      <button className="button secondary" disabled={data.page + 1 >= data.totalPages} onClick={() => onPage(data.page + 1)}>Next</button>
    </nav>
  )
}
