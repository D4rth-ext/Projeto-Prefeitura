import { useAuth, PERFIS } from '../context/AuthContext'

const TUTORIAIS_POR_PERFIL = {
  [PERFIS.TECNICO]: {
    titulo: 'Tutorial do técnico',
    descricao: 'Veja como acompanhar e atender os chamados atribuídos à equipe técnica.',
    videoId: 'VYhDWyL7FHo'
  },
  [PERFIS.ATENDENTE]: {
    titulo: 'Tutorial do atendente',
    descricao: 'Veja como fazer a triagem e organizar o atendimento dos chamados.',
    videoId: 'U-GDxWJMJH0'
  },
  [PERFIS.SOLICITANTE]: {
    titulo: 'Tutorial do solicitante',
    descricao: 'Veja como abrir um chamado e acompanhar o atendimento.',
    videoId: 'C_-U2pyXQe4'
  },
  [PERFIS.ADMIN]: {
    titulo: 'Tutorial do administrador',
    descricao: 'Veja como administrar usuários e utilizar as ferramentas do sistema.',
    videoId: 'Dh5DmCisqr8'
  }
}

export default function Tutoriais() {
  const { usuario } = useAuth()
  const tutorial = TUTORIAIS_POR_PERFIL[usuario?.perfil] || TUTORIAIS_POR_PERFIL[PERFIS.SOLICITANTE]
  const linkYoutube = `https://www.youtube.com/watch?v=${tutorial.videoId}`

  return <div>
    <header style={{ background: 'var(--surface)', padding: '16px 24px', borderBottom: '1px solid var(--border)' }}>
      <h1 style={{ fontSize: 18, fontWeight: 500, margin: 0 }}>Tutoriais</h1>
    </header>
    <div className="content" style={{ maxWidth: 1080 }}>
      <section className="card" style={{ padding: 24 }}>
        <h2 style={{ marginTop: 0 }}>{tutorial.titulo}</h2>
        <p className="muted">{tutorial.descricao}</p>
        <div style={{ width: '100%', aspectRatio: '16 / 9', marginTop: 20, background: '#000', borderRadius: 10, overflow: 'hidden' }}>
          <iframe
            src={`https://www.youtube-nocookie.com/embed/${tutorial.videoId}?rel=0`}
            title={tutorial.titulo}
            allow="accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture; web-share"
            referrerPolicy="strict-origin-when-cross-origin"
            allowFullScreen
            style={{ width: '100%', height: '100%', border: 0 }}
          />
        </div>
        <p style={{ marginBottom: 0, marginTop: 16 }}>
          <a href={linkYoutube} target="_blank" rel="noreferrer">Abrir este tutorial no YouTube</a>
        </p>
      </section>
    </div>
  </div>
}
