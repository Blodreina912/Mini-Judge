import React, { useEffect, useState } from 'react'
import { createRoot } from 'react-dom/client'
import { api } from './api.js'
import './styles.css'

const starter = `import java.util.*;

public class Main {
    public static void main(String[] args) {
        Scanner in = new Scanner(System.in);

    }
}
`

function App() {
  const [problems, setProblems] = useState([])
  const [problem, setProblem] = useState(null)
  const [code, setCode] = useState(starter)
  const [result, setResult] = useState(null)
  const [history, setHistory] = useState([])
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState('')
  const fail = e => setError(e.message)

  const open = id => api('/problems/' + id).then(p => { setProblem(p); setCode(starter); setResult(null) }).catch(fail)
  const loadHistory = () => api('/submissions').then(setHistory).catch(fail)

  useEffect(() => {
    api('/problems').then(list => { setProblems(list); open(list[0].id) }).catch(fail)
    loadHistory()
  }, [])

  async function submit() {
    setBusy(true); setError(''); setResult(null)
    try {
      const { id } = await api('/submissions', { problemId: problem.id, code })
      let s
      do {
        await new Promise(r => setTimeout(r, 1000))
        s = await api('/submissions/' + id)
        setResult(s)
      } while (s.status !== 'DONE')
      loadHistory()
    } catch (e) { fail(e) }
    setBusy(false)
  }

  return (
    <div className="layout">
      <section>
        <h1>Mini Judge</h1>
        {problems.map(p => <button key={p.id} disabled={busy} onClick={() => open(p.id)}>{p.title}</button>)}
        {problem && <>
          <h2>{problem.title} <small>{problem.difficulty}</small></h2>
          <p>{problem.statement}</p>
          {problem.samples.map((s, i) => <pre key={i}>{`Input:\n${s.input}\n\nOutput:\n${s.output}`}</pre>)}
        </>}
        <h3>My submissions</h3>
        <ul>{history.map(h => <li key={h.id}>#{h.id} {h.title}: <b>{h.verdict || h.status}</b></li>)}</ul>
      </section>
      <section>
        <textarea value={code} onChange={e => setCode(e.target.value)} spellCheck={false} />
        <button disabled={busy || !problem} onClick={submit}>{busy ? 'Judging...' : 'Submit'}</button>
        <p className="error">{error}</p>
        {result && <div>
          <h3 className={result.verdict === 'AC' ? 'pass' : 'error'}>{result.verdict || result.status}</h3>
          <pre>{result.details}</pre>
        </div>}
      </section>
    </div>
  )
}

createRoot(document.getElementById('root')).render(<App />)
