import { Link, NavLink, Outlet, useNavigate } from 'react-router';
import { NotificacoesProvider, sair, useAutenticacao } from '../d5';
import { Notificacoes } from '../d5/bootstrap/Notificacoes';
import { ReautenticacaoProvider } from '../d5/bootstrap/ReautenticacaoProvider';

export function App() {
  const { autenticado, autorizacoesDe } = useAutenticacao();
  const navegar = useNavigate();

  async function aoSair() {
    await sair();
    navegar('/login');
  }

  return (
    <NotificacoesProvider>
      <ReautenticacaoProvider>
        <nav className="navbar navbar-expand-lg navbar-dark bg-dark shadow-sm">
          <div className="container">
            <Link className="navbar-brand d-flex align-items-center gap-2" to="/">
              <strong>Cesbank</strong>
            </Link>
            {autenticado && (
              <div className="navbar-collapse show">
                <ul className="navbar-nav">
                  {/* Um item de menu por agregado, protegido por autorizacoesDe('agregado')?.buscar */}
                  {autorizacoesDe('compraCartao')?.buscar && (
                    <li className="nav-item">
                      <NavLink className="nav-link" to="/cartoes/compra-cartao/compra">
                        Compras no cartão
                      </NavLink>
                    </li>
                  )}
                  {autorizacoesDe('fatura')?.buscar && (
                    <li className="nav-item">
                      <NavLink className="nav-link" to="/cartoes/fatura/faturas">
                        Faturas
                      </NavLink>
                    </li>
                  )}
                  {autorizacoesDe('contestacao')?.buscar && (
                    <li className="nav-item">
                      <NavLink className="nav-link" to="/contestacoes/contestacao/contestacoes">
                        Contestações
                      </NavLink>
                    </li>
                  )}
                </ul>
                <ul className="navbar-nav ms-auto">
                  <li className="nav-item">
                    <button className="btn btn-link nav-link" type="button" onClick={aoSair}>
                      Sair
                    </button>
                  </li>
                </ul>
              </div>
            )}
          </div>
        </nav>
        <Notificacoes />
        <Outlet />
      </ReautenticacaoProvider>
    </NotificacoesProvider>
  );
}
