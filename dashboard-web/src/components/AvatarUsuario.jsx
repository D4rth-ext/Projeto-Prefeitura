import { useEffect, useState } from 'react'
import { api } from '../api/client'

export default function AvatarUsuario({ endpoint, nome = 'Usuário', tamanho = 42, refreshKey, className = '' }) {
  const [foto, setFoto] = useState('')

  useEffect(() => {
    let ativo = true
    let urlLocal = ''
    setFoto('')
    api.get(endpoint, { responseType: 'blob' })
      .then(({ data }) => {
        if (!ativo) return
        urlLocal = URL.createObjectURL(data)
        setFoto(urlLocal)
      })
      .catch(() => { if (ativo) setFoto('') })
    return () => {
      ativo = false
      if (urlLocal) URL.revokeObjectURL(urlLocal)
    }
  }, [endpoint, refreshKey])

  const estilo = {
    width: tamanho, height: tamanho, flex: '0 0 ' + tamanho + 'px',
    display: 'inline-grid', placeItems: 'center', borderRadius: '50%',
    objectFit: 'cover', color: 'var(--green)', background: 'var(--green-pale)',
    border: '1px solid var(--border)'
  }

  return foto
    ? <img className={className} src={foto} alt={'Foto de ' + nome} style={estilo} />
    : <span className={className} role="img" aria-label={'Sem foto de ' + nome} style={estilo}>
        <i className="ti ti-user-circle" aria-hidden="true" style={{ fontSize: Math.round(tamanho * 0.65) }} />
      </span>
}
