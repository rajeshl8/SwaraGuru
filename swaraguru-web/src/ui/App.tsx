import React, { useMemo, useRef, useState } from 'react'
import { calibrateSa, recordPhrase, analyzePhrase, MOHANAM, LessonPhrase } from '../core'

const phrase: LessonPhrase = { id: 1, swaras: ['S','R2','G3','R2','S'], targetMs: 4000 }

export default function App(){
  const [saHz, setSaHz] = useState<number | null>(null)
  const [busy, setBusy] = useState(false)
  const [status, setStatus] = useState('Welcome! 1) Calibrate Sa, then 2) Practice the phrase.')
  const [detected, setDetected] = useState<string[] | null>(null)
  const [score, setScore] = useState<number | null>(null)
  const [hint, setHint] = useState<string>('')

  async function doCalibrate(){
    try{
      setBusy(true); setStatus('Listening… Hum Sa–Pa–Sa for ~10s')
      const hz = await calibrateSa()
      setSaHz(hz); setStatus(`Saved Sa = ${hz.toFixed(1)} Hz`)
    }catch(e:any){
      setStatus('Calibration failed. Give mic permission and try in a quiet room.')
    }finally{ setBusy(false) }
  }

  async function doPractice(){
    if(!saHz){ setStatus('Please calibrate Sa first.'); return }
    try{
      setBusy(true); setStatus('Recording… Sing now.')
      const audio = await recordPhrase(5) // seconds
      const res = await analyzePhrase(audio, saHz, MOHANAM, phrase)
      setDetected(res.detected); setScore(res.score); setHint(res.hint)
      setStatus('Done. See results below.')
    }catch(e:any){
      console.error(e)
      setStatus('Recording/analyzing failed. Make sure you allowed microphone access.')
    }finally{ setBusy(false) }
  }

  return (
    <div className="container">
      <h1>SwaraGuru (Web)</h1>
      <div className="row muted"><span className="tag">PWA</span><span className="tag">WebAudio</span><span className="tag">Mohanam</span></div>
      <br/>
      <div className="grid">
        <div className="card">
          <h2>1) Calibrate Shruti (Sa)</h2>
          <p>Hum Sa–Pa–Sa for around 10 seconds. We’ll detect your tonic (Sa).</p>
          <div className="row">
            <button onClick={doCalibrate} disabled={busy}>Start Calibration</button>
            <div className="pill">Sa: <b>{saHz ? saHz.toFixed(1) + ' Hz' : '--'}</b></div>
          </div>
        </div>
        <div className="card">
          <h2>2) Practice Phrase 1</h2>
          <p>Target swaras: <b>S R2 G3 R2 S</b> (Raga: Mohanam)</p>
          <div className="row">
            <button onClick={doPractice} disabled={busy || !saHz}>Record & Analyze</button>
          </div>
        </div>
      </div>
      <br/>
      <div className="card">
        <h3>Status</h3>
        <p className="muted">{status}</p>
      </div>
      <br/>
      <div className="grid">
        <div className="card">
          <h3>Detected Swara Sequence</h3>
          {!detected ? <p className="muted">Run a practice to see detected swaras.</p> :
            <div>{detected.map((s,i)=>(<span key={i} className="swara">{s}</span>))}</div>}
        </div>
        <div className="card">
          <h3>Score</h3>
          {score==null ? <p className="muted">No score yet.</p> :
            <div>
              <div className="meter"><div style={{width: `${Math.round(score*100)}%`}}/></div>
              <p className={score>0.7?'good':'bad'}><b>{Math.round(score*100)}%</b></p>
              <p className="muted">{hint || 'Great job!'}</p>
            </div>
          }
        </div>
      </div>
      <br/>
      <div className="card">
        <h3>Tips</h3>
        <ul>
          <li>Use headphones for reference playback to avoid feedback.</li>
          <li>Try in a quiet room; speak/sing close to the mic.</li>
          <li>iOS Safari requires HTTPS or localhost to access the microphone.</li>
        </ul>
      </div>
    </div>
  )
}
