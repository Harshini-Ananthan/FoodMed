const titles = {
  POTENTIAL_MATCH: 'Potential allergen matches',
  NO_MATCH_DETECTED: 'No matching allergens detected',
  UNABLE_TO_DETERMINE: 'Unable to determine',
}

export const analysisTitle = status => titles[status]

export default function AnalysisFeedback({ result }) {
  return (
    <div className={'analysis-feedback analysis-' + result.status.toLowerCase()} role="status">
      <h3>{analysisTitle(result.status)}</h3>
      {result.matches.length > 0 && (
        <ul className="analysis-matches">
          {result.matches.map(match => (
            <li key={match.allergy}><strong>{match.allergy}</strong><span>{match.matchedTerms.join(', ')}</span></li>
          ))}
        </ul>
      )}
      <p>{result.warning}</p>
    </div>
  )
}
