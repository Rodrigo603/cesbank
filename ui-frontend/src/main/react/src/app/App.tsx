import { Link, NavLink, Outlet, useNavigate } from 'react-router';
import { NotificacoesProvider, sair, useAutenticacao } from '../d5';
import type { IAgregadoAutorizacoes } from '../d5/autenticacao';
import { Notificacoes } from '../d5/bootstrap/Notificacoes';
import { ReautenticacaoProvider } from '../d5/bootstrap/ReautenticacaoProvider';
import { MenuIntegrante5 } from './agendamentos/agendamento/MenuIntegrante5';

/** Autorizações da contestação (F012): o cliente abre; o analista conduz a análise. */
type AutorizacoesContestacao = IAgregadoAutorizacoes & { abrir: boolean; analisar: boolean };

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
                  {autorizacoesDe<AutorizacoesContestacao>('contestacao')?.abrir && (
                    <li className="nav-item">
                      <NavLink className="nav-link" to="/contestacoes/contestacao/contestacoes">
                        Contestações
                      </NavLink>
                    </li>
                  )}
                  {autorizacoesDe<AutorizacoesContestacao>('contestacao')?.analisar && (
                    <li className="nav-item">
                      <NavLink className="nav-link" to="/contestacoes/contestacao/atendimento">
                        Atendimento
                      </NavLink>
                    </li>
                  )}
                  <li className="nav-item">
                    <Link className="nav-link" to="/operacoesbancarias/conta-bancaria/pesquisa">
                      Contas
                    </Link>
                  </li>
                  <li className="nav-item">
                    <Link className="nav-link" to="/operacoesbancarias/transferencia/pesquisa">
                      Transferências
                    </Link>
                  </li>
                  <li className="nav-item">
                    <Link className="nav-link" to="/investimentos/aplicacao/pesquisa">
                      Investimentos
                    </Link>
                  </li>
                  <li className="nav-item">
                    <Link className="nav-link" to="/investimentos/produto-investimento/pesquisa">
                      Produtos
                    </Link>
                  </li>
                  <MenuIntegrante5 />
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
