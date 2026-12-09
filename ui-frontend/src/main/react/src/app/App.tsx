import { Link, NavLink, Outlet, useNavigate } from 'react-router';
import { limparOperacoesConjuntas } from '../d5/api';
import { NotificacoesProvider, sair, useAutenticacao } from '../d5';
import type { IAgregadoAutorizacoes } from '../d5/autenticacao';
import { Notificacoes } from '../d5/bootstrap/Notificacoes';
import { ReautenticacaoProvider } from '../d5/bootstrap/ReautenticacaoProvider';
import { MenuIntegrante5 } from './agendamentos/agendamento/MenuIntegrante5';
import { Icone, MarcaCesbank, type NomeIcone } from './Icone';

/** Autorizações da contestação (F012): o cliente abre; o analista conduz a análise. */
type AutorizacoesContestacao = IAgregadoAutorizacoes & { abrir: boolean; analisar: boolean };

function ItemMenu({ para, icone, texto }: { para: string; icone: NomeIcone; texto: string }) {
  return (
    <li className="nav-item">
      <NavLink className="nav-link" to={para}>
        <Icone nome={icone} />
        {texto}
      </NavLink>
    </li>
  );
}

export function App() {
  const { autenticado, usuario, autorizacoesDe } = useAutenticacao();
  const navegar = useNavigate();
  const contestacao = autorizacoesDe<AutorizacoesContestacao>('contestacao');
  const cadastro = autorizacoesDe<IAgregadoAutorizacoes & { revisar: boolean }>(
    'solicitacaoAberturaConta',
  );

  async function aoSair() {
    await sair();
    limparOperacoesConjuntas();
    navegar('/login');
  }

  return (
    <NotificacoesProvider>
      <ReautenticacaoProvider>
        <header className="cb-topo">
          <div className="cb-topo-interno">
            <Link className="navbar-brand" to="/">
              <MarcaCesbank />
              Cesbank
            </Link>
            {autenticado && (
              <div className="cb-sessao">
                <span className="cb-usuario">
                  <span className="cb-avatar" aria-hidden="true">
                    {usuario?.charAt(0)}
                  </span>
                  <span className="cb-usuario-nome">{usuario}</span>
                </span>
                <button className="cb-sair" type="button" onClick={aoSair}>
                  <Icone nome="sair" tamanho={18} />
                  Sair
                </button>
              </div>
            )}
          </div>
        </header>
        <div className={autenticado ? 'cb-corpo com-menu' : 'cb-corpo'}>
          {autenticado && (
            <nav className="cb-menu" aria-label="Menu principal">
              <div className="cb-menu-grupos">
                <section className="cb-menu-grupo">
                  <h2 className="cb-menu-titulo">Conta</h2>
                  <ul className="navbar-nav">
                    <ItemMenu para="/inicio" icone="inicio" texto="Início" />
                    <ItemMenu
                      para="/operacoesbancarias/conta-bancaria/pesquisa"
                      icone="conta"
                      texto="Contas"
                    />
                    <ItemMenu
                      para="/operacoesbancarias/transferencia/pesquisa"
                      icone="transferencia"
                      texto="Transferências"
                    />
                    <ItemMenu
                      para="/cadastro/conta-conjunta/pesquisa"
                      icone="conta"
                      texto="Contas conjuntas"
                    />
                    {autorizacoesDe('boleto')?.buscar && (
                      <ItemMenu
                        para="/operacoesbancarias/boleto/pesquisa"
                        icone="fatura"
                        texto="Boletos"
                      />
                    )}
                  </ul>
                </section>
                <section className="cb-menu-grupo">
                  <h2 className="cb-menu-titulo">Cartões</h2>
                  <ul className="navbar-nav">
                    {autorizacoesDe('cartaoCredito')?.buscar && (
                      <ItemMenu
                        para="/cartoes/cartao-credito/pesquisa"
                        icone="cartao"
                        texto="Meus cartões"
                      />
                    )}
                    {autorizacoesDe('compraCartao')?.buscar && (
                      <ItemMenu
                        para="/cartoes/compra-cartao/compra"
                        icone="cartao"
                        texto="Compras no cartão"
                      />
                    )}
                    {autorizacoesDe('fatura')?.buscar && (
                      <ItemMenu para="/cartoes/fatura/faturas" icone="fatura" texto="Faturas" />
                    )}
                  </ul>
                </section>
                <section className="cb-menu-grupo">
                  <h2 className="cb-menu-titulo">Investimentos</h2>
                  <ul className="navbar-nav">
                    <ItemMenu
                      para="/investimentos/aplicacao/pesquisa"
                      icone="investimento"
                      texto="Investimentos"
                    />
                    <ItemMenu
                      para="/investimentos/caixinha/pesquisa"
                      icone="investimento"
                      texto="Caixinhas"
                    />
                    <ItemMenu
                      para="/investimentos/produto-investimento/pesquisa"
                      icone="produto"
                      texto="Produtos"
                    />
                  </ul>
                </section>
                <section className="cb-menu-grupo">
                  <h2 className="cb-menu-titulo">Serviços</h2>
                  <ul className="navbar-nav">
                    <MenuIntegrante5 />
                    {autorizacoesDe('vinculoChavePix')?.buscar && (
                      <ItemMenu
                        para="/chavespix/vinculo-chave-pix/pesquisa"
                        icone="documento"
                        texto="Chaves Pix"
                      />
                    )}
                    {autorizacoesDe('dadosCliente')?.buscar && (
                      <ItemMenu
                        para="/identidadeacesso/dados-cliente"
                        icone="documento"
                        texto="Meus dados"
                      />
                    )}
                    {cadastro?.incluir && (
                      <ItemMenu
                        para="/cadastro/solicitacao-abertura-conta/inclusao"
                        icone="conta"
                        texto="Abrir conta"
                      />
                    )}
                    {cadastro?.revisar && (
                      <ItemMenu
                        para="/cadastro/solicitacao-abertura-conta/revisao"
                        icone="documento"
                        texto="Revisar cadastros"
                      />
                    )}
                    {autorizacoesDe('propostaCredito')?.buscar && (
                      <ItemMenu
                        para="/credito/proposta-credito/inclusao"
                        icone="conta"
                        texto="Empréstimo"
                      />
                    )}
                    {autorizacoesDe('contratoEmprestimo')?.buscar && (
                      <ItemMenu
                        para="/credito/contrato-emprestimo/pesquisa"
                        icone="documento"
                        texto="Meus contratos"
                      />
                    )}
                  </ul>
                </section>
                <section className="cb-menu-grupo">
                  <h2 className="cb-menu-titulo">Ajuda</h2>
                  <ul className="navbar-nav">
                    {contestacao?.abrir && (
                      <ItemMenu
                        para="/contestacoes/contestacao/contestacoes"
                        icone="contestacao"
                        texto="Contestações"
                      />
                    )}
                    {contestacao?.analisar && (
                      <ItemMenu
                        para="/contestacoes/contestacao/atendimento"
                        icone="atendimento"
                        texto="Atendimento"
                      />
                    )}
                  </ul>
                </section>
              </div>
            </nav>
          )}
          <div className="cb-conteudo">
            <Outlet />
          </div>
        </div>
        <Notificacoes />
      </ReautenticacaoProvider>
    </NotificacoesProvider>
  );
}
