export type LessonPhrase = { id:number; swaras:string[]; targetMs:number }

export const MOHANAM = [
  { name: 'S',  cents: 0   },
  { name: 'R2', cents: 204 },
  { name: 'G3', cents: 386 },
  { name: 'P',  cents: 702 },
  { name: 'D2', cents: 906 },
]

export async function calibrateSa(): Promise<number>{
  const ctx = new (window.AudioContext || (window as any).webkitAudioContext)()
  const stream = await navigator.mediaDevices.getUserMedia({ audio: true })
  const src = ctx.createMediaStreamSource(stream)
  const analyser = ctx.createAnalyser()
  analyser.fftSize = 2048
  src.connect(analyser)

  const buf = new Float32Array(analyser.fftSize)
  const pitches:number[] = []
  const start = performance.now()
  return await new Promise<number>((resolve, reject)=>{
    function loop(){
      analyser.getFloatTimeDomainData(buf)
      const f0 = estimateF0Autocorr(buf, ctx.sampleRate)
      if (f0 && f0 > 70 && f0 < 900) pitches.push(f0)
      if (performance.now() - start > 10_000){
        stream.getTracks().forEach(t=>t.stop())
        if (pitches.length < 20) { reject(new Error('Not enough stable frames')); return }
        pitches.sort((a,b)=>a-b)
        const trim = Math.min(10, Math.floor(pitches.length*0.1))
        const core = pitches.slice(trim, pitches.length - trim)
        const mean = core.reduce((a,b)=>a+b,0)/core.length
        resolve(mean)
        return
      }
      requestAnimationFrame(loop)
    }
    loop()
  })
}

export async function recordPhrase(seconds:number): Promise<{ pcm:Float32Array, sampleRate:number }>{

  const ctx = new (window.AudioContext || (window as any).webkitAudioContext)()
  const stream = await navigator.mediaDevices.getUserMedia({ audio: true })
  const src = ctx.createMediaStreamSource(stream)
  const analyser = ctx.createAnalyser()
  analyser.fftSize = 2048
  src.connect(analyser)

  const blocks:Float32Array[] = []
  const buf = new Float32Array(analyser.fftSize)
  const start = performance.now()
  return await new Promise((resolve)=>{
    function loop(){
      analyser.getFloatTimeDomainData(buf)
      blocks.push(new Float32Array(buf))
      if (performance.now() - start > seconds*1000){
        stream.getTracks().forEach(t=>t.stop())
        const merged = mergeBlocks(blocks)
        resolve({ pcm: merged, sampleRate: ctx.sampleRate })
        return
      }
      requestAnimationFrame(loop)
    }
    loop()
  })
}

export async function analyzePhrase(
  audio: { pcm:Float32Array, sampleRate:number },
  saHz:number,
  raga:{ name:string, cents:number }[],
  target:{ id:number, swaras:string[], targetMs:number }
): Promise<{ detected:string[], score:number, hint:string }>{

  const { pcm, sampleRate } = audio
  // Frame into 30ms windows, hop 15ms
  const frameSize = Math.floor(0.03 * sampleRate)
  const hop = Math.floor(0.015 * sampleRate)
  const cents: number[] = []
  const swaras: string[] = []
  for (let i=0; i+frameSize<=pcm.length; i+=hop){
    const frame = pcm.subarray(i, i+frameSize)
    const f0 = estimateF0Autocorr(frame, sampleRate)
    if (!f0 || f0 < 70 || f0 > 1000) continue
    const c = 1200*Math.log2(f0/saHz)
    cents.push(c)
    const sw = snapToSwara(c, raga)
    swaras.push(sw.name)
  }
  // collapse repeats
  const collapsed: string[] = []
  for (let i=0; i<swaras.length; i++){
    if (i===0 || swaras[i] !== swaras[i-1]) collapsed.push(swaras[i])
  }
  const score = alignScore(collapsed, target.swaras)
  const hint = buildHint(collapsed, target.swaras)
  return { detected: collapsed, score, hint }
}

// --- DSP & helpers ---

export function estimateF0Autocorr(frame: Float32Array, sampleRate:number): number | null {
  const n = frame.length
  if (n < 256) return null
  // remove DC
  let mean = 0; for (let i=0;i<n;i++) mean += frame[i]; mean /= n
  const buf = new Float32Array(n)
  for (let i=0;i<n;i++) buf[i] = frame[i] - mean

  // autocorr
  const minF = 80, maxF = 900
  const minLag = Math.floor(sampleRate / maxF)
  const maxLag = Math.min(n-1, Math.floor(sampleRate / minF))
  const ac = new Float32Array(maxLag+1)
  for (let lag=0; lag<=maxLag; lag++){
    let sum = 0
    for (let i=0; i+lag<n; i++) sum += buf[i]*buf[i+lag]
    ac[lag] = sum
  }
  let bestLag = -1, bestVal = -Infinity
  for (let lag=minLag; lag<=maxLag; lag++){
    const v = ac[lag]
    if (v > bestVal){ bestVal = v; bestLag = lag }
  }
  if (bestLag <= 0) return null
  return sampleRate / bestLag
}

function mergeBlocks(blocks: Float32Array[]): Float32Array {
  const len = blocks.reduce((a,b)=>a+b.length, 0)
  const out = new Float32Array(len)
  let o=0
  for (const b of blocks){ out.set(b, o); o+=b.length }
  return out
}

export function snapToSwara(cents:number, raga:{ name:string, cents:number }[]){
  let best = raga[0]; let bestErr = Number.POSITIVE_INFINITY
  for (const s of raga){
    const err = Math.abs(cents - s.cents)
    if (err < bestErr){ bestErr = err; best = s }
  }
  return best
}

export function alignScore(pred:string[], target:string[]): number {
  if (pred.length===0) return 0
  const n = pred.length, m = target.length
  const dp = Array.from({length:n+1}, ()=>Array(m+1).fill(1e9))
  dp[0][0] = 0
  for (let i=0;i<=n;i++){
    for (let j=0;j<=m;j++){
      if (i<n && j<m){
        const cost = pred[i]===target[j] ? 0 : 1
        dp[i+1][j+1] = Math.min(dp[i+1][j+1], dp[i][j] + cost)
      }
      if (i<n) dp[i+1][j] = Math.min(dp[i+1][j], dp[i][j] + 1) // del
      if (j<m) dp[i][j+1] = Math.min(dp[i][j+1], dp[i][j] + 1) // ins
    }
  }
  const dist = dp[n][m]
  const maxLen = Math.max(n,m)
  return Math.max(0, Math.min(1, 1 - dist / maxLen))
}

function buildHint(pred:string[], target:string[]): string {
  if (pred.length===0) return 'Couldn’t detect notes. Try a bit louder in a quiet room.'
  const m = Math.min(pred.length, target.length)
  const issues:string[] = []
  for (let i=0;i<m;i++){
    if (pred[i] !== target[i]) issues.push(`At step ${i+1}, aim for ${target[i]}`)
  }
  return issues.join('; ')
}
