import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { Fragment, useEffect, useState } from 'react';
import { Link, useSearchParams } from 'react-router';
import { mensagemErro } from '../../../d5';
import { formatarData, formatarDataHora, formatarMoeda } from '../../cartoes/formatacao';
import { Relogio } from '../../demonstracao/Relogio';
import estilos from '../contestacoes.module.css';
import {
  atualizarContestacoes,
  consultaContestacoes,
  consultaMinhasContestacoes,
  contestacaoApi,
  type Contestacao,
  type SituacaoContestacao,
  type TipoObjetoContestado,
} from './contestacao.api';
export { carregarContestacoes as loader } from './contestacao.api';

const AVISOS_VISIVEIS = 2;

const SITUACOES: Record<SituacaoContestacao, string> = {
  ABERTA: 'Aberta',
  EM_ANALISE: 'Em análise',
  PROCEDENTE: 'Procedente',
  IMPROCEDENTE: 'Improcedente',
  ENCERRADA: 'Encerrada',
};

function classeSituacao(situacao: SituacaoContestacao) {
  if (situacao === 'PROCEDENTE') return `${estilos['estado']} ${estilos['ativo']}`;
  if (situacao === 'IMPROCEDENTE') return `${estilos['estado']} ${estilos['inativo']}`;
  return estilos['estado'];
}

/** Texto do que acontece com o valor enquanto a contestação corre e depois da decisão. */
function situacaoDoValor(c: Contestacao) {
  if (c.devolucao) {
    const destino = c.objeto.tipo === 'COMPRA_CARTAO' ? 'como crédito na fatura' : 'na sua conta';
    return c.devolucao.efetivadaEm
      ? `${formatarMoeda(c.devolucao.valor)} devolvidos ${destino} em ${formatarDataHora(c.devolucao.efetivadaEm)}.`
      : `Devolução de ${formatarMoeda(c.devolucao.valor)} ${destino} prevista até ${formatarDataHora(c.devolucao.efetivarAte)}.`;
  }
  if (c.bloqueio) {
    return c.bloqueio.liberadoEm
      ? `O bloqueio de ${formatarMoeda(c.bloqueio.valor)} na conta que recebeu foi liberado em ${formatarDataHora(c.bloqueio.liberadoEm)}.`
      : `${formatarMoeda(c.bloqueio.valor)} bloqueados na conta que recebeu desde ${formatarDataHora(c.bloqueio.bloqueadoEm)}.`;
  }
  return null;
}

/**
 * F012, RN001 a RN006, RN011 e RN012: contestar uma compra do cartão ou uma transferência da conta e
 * acompanhar as ocorrências.
 */
export function Contestacoes() {
  const { data: dados } = useSuspenseQuery(consultaContestacoes);
  const { data: lista } = useSuspenseQuery(consultaMinhasContestacoes);
  const [parametros] = useSearchParams();
  const [tipo, definirTipo] = useState<TipoObjetoContestado>(
    parametros.get('transacao') ? 'TRANSACAO_CONTA' : 'COMPRA_CARTAO',
  );
  const [referencia, definirReferencia] = useState(
    parametros.get('compra') ?? parametros.get('transacao') ?? '',
  );
  const [motivo, definirMotivo] = useState('');
  const [indicioFraude, definirIndicioFraude] = useState(false);
  const [erro, definirErro] = useState('');
  const [aberta, definirAberta] = useState<Contestacao>();
  const [detalhadas, definirDetalhadas] = useState<string[]>([]);
  const [todosAvisos, definirTodosAvisos] = useState(false);

  useEffect(() => {
    if (!todosAvisos) return;
    const fecharComEsc = (e: KeyboardEvent) => e.key === 'Escape' && definirTodosAvisos(false);
    window.addEventListener('keydown', fecharComEsc);
    return () => window.removeEventListener('keydown', fecharComEsc);
  }, [todosAvisos]);

  const contestacoes = lista.resultado.projecoes;
  const compra = tipo === 'COMPRA_CARTAO';
  const opcoes = compra ? dados.contestaveis : dados.transacoes;

  function escolherTipo(novo: TipoObjetoContestado) {
    definirTipo(novo);
    definirReferencia('');
    definirErro('');
  }

  function alternar(protocolo: string) {
    definirDetalhadas((atuais) =>
      atuais.includes(protocolo) ? atuais.filter((p) => p !== protocolo) : [...atuais, protocolo],
    );
  }

  const abertura = useMutation({
    mutationFn: () => contestacaoApi.abrir({ tipo, referencia, motivo, indicioFraude }),
    onMutate: () => {
      definirErro('');
      definirAberta(undefined);
    },
    onSuccess: async (nova) => {
      definirAberta(nova);
      definirReferencia('');
      definirMotivo('');
      definirIndicioFraude(false);
      await atualizarContestacoes();
    },
    onError: (e) => definirErro(mensagemErro(e)),
  });

  return (
    <main className={estilos['tela']}>
      <h1>Contestações</h1>
      <p>
        Você pode contestar uma compra do cartão ou uma transferência até{' '}
        {dados.prazoContestacaoDias} dias depois dela. A resposta vem em até{' '}
        {dados.prazoAnaliseDiasUteis} dias úteis.
      </p>
      <nav className={estilos['navegacao']}>
        <Link to="/inicio">Início</Link>
        <Link to="/cartoes/fatura/faturas">Faturas</Link>
        <Link to="/cartoes/compra-cartao/compra">Compras no cartão</Link>
      </nav>

      <div className={estilos['grade']}>
        <form
          className={estilos['cartao']}
          noValidate
          onSubmit={(e) => {
            e.preventDefault();
            abertura.mutate();
          }}
        >
          <h2>Abrir contestação</h2>
          <fieldset className={estilos['formas']}>
            <legend>O que você quer contestar</legend>
            <label className={estilos['opcao']}>
              <input
                type="radio"
                name="tipo"
                checked={compra}
                onChange={() => escolherTipo('COMPRA_CARTAO')}
              />
              Compra do cartão
            </label>
            <label className={estilos['opcao']}>
              <input
                type="radio"
                name="tipo"
                checked={!compra}
                onChange={() => escolherTipo('TRANSACAO_CONTA')}
              />
              Transferência da conta
            </label>
          </fieldset>
          {opcoes.length === 0 ? (
            <div className={estilos['vazio']}>
              {compra ? 'Nenhuma compra' : 'Nenhuma transferência'} nos últimos{' '}
              {dados.prazoContestacaoDias} dias.
            </div>
          ) : (
            <>
              <label>
                {compra ? 'Compra' : 'Transferência'}
                <select value={referencia} onChange={(e) => definirReferencia(e.target.value)}>
                  <option value="">
                    {compra ? 'Escolha a compra' : 'Escolha a transferência'}
                  </option>
                  {opcoes.map((c) => (
                    <option
                      key={c.objeto.referencia}
                      value={c.objeto.referencia}
                      disabled={c.protocoloEmAberto !== null}
                    >
                      {c.objeto.descricao}, {formatarMoeda(c.objeto.valor)}
                      {c.protocoloEmAberto !== null && ` (em contestação: ${c.protocoloEmAberto})`}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                Motivo
                <textarea
                  value={motivo}
                  maxLength={500}
                  onChange={(e) => definirMotivo(e.target.value)}
                  placeholder="Conte o que aconteceu: não reconhece a compra, valor errado, produto não entregue…"
                />
              </label>
              <label className={estilos['marcacao']}>
                <input
                  type="checkbox"
                  checked={indicioFraude}
                  onChange={(e) => definirIndicioFraude(e.target.checked)}
                />
                Suspeito de fraude
              </label>
              <p className={estilos['dica']}>
                {compra
                  ? 'Numa compra do cartão, a cobrança fica suspensa até a decisão, com ou sem suspeita de fraude.'
                  : 'Com suspeita de fraude, o valor fica bloqueado na conta de quem recebeu até a decisão.'}
              </p>
            </>
          )}
          {erro && (
            <p role="alert" className={estilos['erro']}>
              {erro}
            </p>
          )}
          {aberta && (
            <p role="status" className={estilos['sucesso']}>
              Contestação aberta. Protocolo <strong>{aberta.protocolo}</strong>, resposta até{' '}
              {formatarData(aberta.prazoResposta)}.{' '}
              {aberta.objeto.tipo === 'COMPRA_CARTAO'
                ? 'A compra saiu da cobrança até a decisão.'
                : aberta.bloqueio
                  ? `${formatarMoeda(aberta.bloqueio.valor)} ficaram bloqueados na conta que recebeu.`
                  : 'Sem suspeita de fraude, o valor não é bloqueado.'}
            </p>
          )}
          <div className={estilos['acoes']}>
            <button type="submit" disabled={abertura.isPending || !referencia}>
              {abertura.isPending ? 'Abrindo…' : 'Abrir contestação'}
            </button>
          </div>
        </form>

        <section className={`${estilos['cartao']} ${estilos['cartaoAvisos']}`} aria-label="Avisos">
          <div className={estilos['cabecalhoAvisos']}>
            <h2>Avisos</h2>
            {dados.notificacoes.length > AVISOS_VISIVEIS && (
              <button
                type="button"
                className={estilos['mais']}
                aria-label={`Ver todos os ${dados.notificacoes.length} avisos`}
                title="Ver todos os avisos"
                onClick={() => definirTodosAvisos(true)}
              >
                <svg
                  width="18"
                  height="18"
                  viewBox="0 0 24 24"
                  fill="currentColor"
                  aria-hidden="true"
                >
                  <circle cx="5" cy="12" r="2" />
                  <circle cx="12" cy="12" r="2" />
                  <circle cx="19" cy="12" r="2" />
                </svg>
              </button>
            )}
          </div>
          {dados.notificacoes.length === 0 ? (
            <div className={estilos['vazio']}>Nenhum aviso.</div>
          ) : (
            <ul className={estilos['avisos']}>
              {dados.notificacoes.slice(0, AVISOS_VISIVEIS).map((n, indice) => (
                <li key={indice}>
                  <time>{formatarDataHora(n.momento)}</time>
                  {n.mensagem}
                </li>
              ))}
            </ul>
          )}
          {dados.notificacoes.length > AVISOS_VISIVEIS && (
            <button
              type="button"
              className={estilos['verTodos']}
              onClick={() => definirTodosAvisos(true)}
            >
              Ver mais {dados.notificacoes.length - AVISOS_VISIVEIS}{' '}
              {dados.notificacoes.length - AVISOS_VISIVEIS === 1 ? 'aviso' : 'avisos'}
            </button>
          )}
        </section>
      </div>

      <section className={estilos['cartao']} aria-label="Minhas contestações">
        <h2>Minhas contestações</h2>
        {contestacoes.length === 0 ? (
          <div className={estilos['vazio']}>Você ainda não abriu contestações.</div>
        ) : (
          <div className={estilos['rolagem']}>
            <table>
              <thead>
                <tr>
                  <th>Protocolo</th>
                  <th>Transação</th>
                  <th className={estilos['numero']}>Valor</th>
                  <th>Situação</th>
                  <th>Resposta até</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {contestacoes.map((c) => {
                  const detalhada = detalhadas.includes(c.protocolo);
                  return (
                    <Fragment key={c.protocolo}>
                      <tr>
                        <td>{c.protocolo}</td>
                        <td>{c.objeto.descricao}</td>
                        <td className={estilos['numero']}>{formatarMoeda(c.objeto.valor)}</td>
                        <td>
                          <span className={classeSituacao(c.situacao)}>
                            {SITUACOES[c.situacao]}
                          </span>
                        </td>
                        <td>{formatarData(c.prazoResposta)}</td>
                        <td>
                          <button
                            type="button"
                            className={estilos['ligacao']}
                            aria-expanded={detalhada}
                            onClick={() => alternar(c.protocolo)}
                          >
                            {detalhada ? 'Ocultar' : 'Ver histórico'}
                          </button>
                        </td>
                      </tr>
                      {detalhada && (
                        <tr className={estilos['detalhe']}>
                          <td colSpan={6}>
                            <p>
                              Motivo: {c.motivo}
                              {c.indicioFraude && ' (com suspeita de fraude)'}
                            </p>
                            {situacaoDoValor(c) && <p>{situacaoDoValor(c)}</p>}
                            <ul className={estilos['historico']}>
                              {c.historico.map((m, indice) => (
                                <li key={indice}>
                                  {SITUACOES[m.situacao]} em {formatarDataHora(m.momento)}, por{' '}
                                  {m.responsavel}
                                  {m.detalhe && `: ${m.detalhe}`}
                                </li>
                              ))}
                            </ul>
                          </td>
                        </tr>
                      )}
                    </Fragment>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {todosAvisos && (
        <div className={estilos['fundoJanela']} onClick={() => definirTodosAvisos(false)}>
          <div
            role="dialog"
            aria-modal="true"
            aria-label="Todos os avisos"
            className={estilos['janela']}
            onClick={(e) => e.stopPropagation()}
          >
            <div className={estilos['cabecalhoAvisos']}>
              <h2>Todos os avisos</h2>
              <button
                type="button"
                className={estilos['mais']}
                aria-label="Fechar"
                autoFocus
                onClick={() => definirTodosAvisos(false)}
              >
                <svg
                  width="18"
                  height="18"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth="2"
                  strokeLinecap="round"
                  aria-hidden="true"
                >
                  <path d="M6 6l12 12M18 6 6 18" />
                </svg>
              </button>
            </div>
            <ul className={`${estilos['avisos']} ${estilos['avisosJanela']}`}>
              {dados.notificacoes.map((n, indice) => (
                <li key={indice}>
                  <time>{formatarDataHora(n.momento)}</time>
                  {n.mensagem}
                </li>
              ))}
            </ul>
          </div>
        </div>
      )}

      <Relogio />
    </main>
  );
}
