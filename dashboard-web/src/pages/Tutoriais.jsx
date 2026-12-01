import { useEffect, useRef, useState } from 'react'
import { useAuth, PERFIS } from '../context/AuthContext'

const PLAYLIST_ID = 'PLGfS8W7JyKfQ'
let youtubeApiPromise

function carregarApiYoutube() {
  if (window.YT?.Player) return Promise.resolve(window.YT)
  if (!youtubeApiPromise) {
    youtubeApiPromise = new Promise((resolve, reject) => {
      const callbackAnterior = window.onYouTubeIframeAPIReady
      window.onYouTubeIframeAPIReady = () => {
        callbackAnterior?.()
        resolve(window.YT)
      }
      let script = document.querySelector('script[src="https://www.youtube.com/iframe_api"]')
      if (!script) {
        script = document.createElement('script')
        script.src = 'https://www.youtube.com/iframe_api'
        script.onerror = () => reject(new Error('Não foi possível carregar o player do YouTube.'))
        document.head.appendChild(script)
      }
    }).catch(error => {
      youtubeApiPromise = undefined
      throw error
    })
  }
  return youtubeApiPromise
}

export default function Tutoriais() {
  const { usuario } = useAuth()
  const playerRef = useRef(null)
  const containerRef = useRef(null)
  const [erroPlayer, setErroPlayer] = useState(false)
  const ehSolicitante = usuario?.perfil === PERFIS.SOLICITANTE
  const titulo = ehSolicitante ? 'Tutorial do solicitante' : 'Tutorial do administrador'
  const descricao = ehSolicitante
    ? 'Veja como abrir um chamado e acompanhar o atendimento.'
    : 'Veja como utilizar as ferramentas de administração do sistema.'
  // A playlist está organizada com Administrador primeiro (índice 0) e Solicitante depois (índice 1).
  const indice = ehSolicitante ? 1 : 0

  useEffect(() => {
    let cancelado = false
    let player
    setErroPlayer(false)
    carregarApiYoutube().then(YT => {
      if (cancelado || !containerRef.current) return
      player = new YT.Player(containerRef.current, {
        width: '100%',
        height: '100%',
        playerVars: { listType: 'playlist', list: PLAYLIST_ID, origin: window.location.origin, rel: 0 },
        events: {
          onReady: event => event.target.cuePlaylist({ listType: 'playlist', list: PLAYLIST_ID, index: indice }),
          onError: () => { if (!cancelado) setErroPlayer(true) }
        }
      })
      playerRef.current = player
    }).catch(() => { if (!cancelado) setErroPlayer(true) })
    return () => {
      cancelado = true
      player?.destroy()
      playerRef.current = null
    }
  }, [indice])

  return <div>
    <header style={{ background: 'var(--surface)', padding: '16px 24px', borderBottom: '1px solid var(--border)' }}>
      <h1 style={{ fontSize: 18, fontWeight: 500, margin: 0 }}>Tutoriais</h1>
    </header>
    <div className="content" style={{ maxWidth: 1080 }}>
      <section className="card" style={{ padding: 24 }}>
        <h2 style={{ marginTop: 0 }}>{titulo}</h2>
        <p className="muted">{descricao}</p>
        <div style={{ width: '100%', aspectRatio: '16 / 9', marginTop: 20, background: '#000', borderRadius: 10, overflow: 'hidden' }}>
          {erroPlayer
            ? <div role="alert" style={{ height: '100%', display: 'grid', placeItems: 'center', padding: 24, color: '#fff', textAlign: 'center' }}>
                Não foi possível carregar o vídeo incorporado. Confira a conexão ou assista pelo YouTube.
              </div>
            : <div ref={containerRef} title={titulo} style={{ width: '100%', height: '100%' }} />}
        </div>
        <p style={{ marginBottom: 0, marginTop: 16 }}>
          <a href={`https://www.youtube.com/playlist?list=${PLAYLIST_ID}&index=${indice + 1}`} target="_blank" rel="noreferrer">
            Abrir este tutorial no YouTube
          </a>
        </p>
      </section>
    </div>
  </div>
}
