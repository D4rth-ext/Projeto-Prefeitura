import { useEffect, useState } from 'react'
import { NavLink, Link } from 'react-router-dom'
import { useAuth, PERFIS } from '../context/AuthContext'
import AvatarUsuario from './AvatarUsuario'

const GESTAO = [PERFIS.ADMIN, PERFIS.ATENDENTE]
const EQUIPE = [...GESTAO, PERFIS.TECNICO]
const ITENS = [
  { to: '/', label: 'Chamados', perfis: null },
  { to: '/historico', label: 'Histórico', perfis: EQUIPE },
  { to: '/agenda', label: 'Agenda técnica', perfis: EQUIPE },
  { to: '/equipamentos', label: 'Equipamentos', perfis: EQUIPE },
  { to: '/setores', label: 'Setores', perfis: GESTAO },
  { to: '/tecnicos', label: 'Usuários', perfis: [PERFIS.ADMIN] },
  { to: '/cadastros-pendentes', label: 'Aprovação de cadastros', perfis: [PERFIS.ADMIN] },
  { to: '/backups', label: 'Descarte de backups', perfis: GESTAO },
  { to: '/relatorios', label: 'Relatórios', perfis: GESTAO }
]
export default function Sidebar() {
  const { usuario, logout } = useAuth()
  const [aberto, setAberto] = useState(false)
  const [modoEscuro, setModoEscuro] = useState(() => localStorage.getItem('modo-escuro') === 'true')
  useEffect(() => { document.documentElement.dataset.theme = modoEscuro ? 'dark' : 'light' }, [modoEscuro])
  function alternarTema() {
    const novo = !modoEscuro
    setModoEscuro(novo)
    localStorage.setItem('modo-escuro', String(novo))
    document.documentElement.dataset.theme = novo ? 'dark' : 'light'
  }
  return <aside className="sidebar">
    <div className="sidebar-brand"><Link to="/" className="sidebar-project"><img src="/logo.png" alt="Brasão de Sant’Ana do Livramento" /><span>Manutenção TI</span></Link><button type="button" className="mobile-menu" aria-label="Abrir ou fechar menu" aria-expanded={aberto} onClick={() => setAberto(v => !v)}><i className="ti ti-menu-2" /></button></div>
    <nav className={aberto ? 'sidebar-nav is-open' : 'sidebar-nav'} aria-label="Navegação principal">
      {ITENS.filter(item => !item.perfis || item.perfis.includes(usuario?.perfil)).map(item => <NavLink key={item.to} to={item.to} end={item.to === '/'} className={({ isActive }) => isActive ? 'sidebar-link active' : 'sidebar-link'} onClick={() => setAberto(false)}>{item.label}</NavLink>)}
    </nav>
    <div className="sidebar-account">
      <button type="button" className="btn-secondary theme-toggle" aria-pressed={modoEscuro} onClick={alternarTema}><i className={modoEscuro ? 'ti ti-sun' : 'ti ti-moon'} aria-hidden="true" /> {modoEscuro ? 'Modo claro' : 'Modo escuro'}</button>
      <NavLink to="/tutoriais" className={({ isActive }) => `btn-secondary sidebar-tutorial-link${isActive ? ' active' : ''}`} onClick={() => setAberto(false)}><i className="ti ti-brand-youtube" aria-hidden="true" /> Tutoriais</NavLink>
      <NavLink to="/perfil" className={({ isActive }) => `sidebar-profile${isActive ? ' active' : ''}`}>
        <AvatarUsuario endpoint="/usuarios/me/foto" nome={usuario?.nome} tamanho={38} refreshKey={usuario?.fotoAtualizadaEm} />
        <div className="profile-copy"><strong>Meu perfil</strong><span>{usuario?.nome}</span><span>{({ ADMIN: 'Administrador', TECNICO: 'Técnico', ATENDENTE: 'Atendente', SOLICITANTE: 'Solicitante' })[usuario?.perfil]}</span></div>
        <i className="ti ti-chevron-right profile-arrow" aria-hidden="true" />
      </NavLink>
      <button type="button" className="btn-secondary" onClick={logout}>Sair</button>
    </div>
  </aside>
}
