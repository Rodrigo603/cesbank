import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { Fragment, useState } from 'react';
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
} from './contestacao.api';
export { carregarContestacoes as loader } from './contestacao.api';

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

/** F012, RN001 a RN004, RN006, RN011 e RN012: contestar uma compra e acompanhar as ocorrências. */
export function Contestacoes() {
  const { data: dados } = useSuspenseQuery(consultaContestacoes);
  const { data: lista } = useSuspenseQuery(consultaMinhasContestacoes);
  const [parametros] = useSearchParams();
  const [referencia, definirReferencia] = useState(parametros.get('compra') ?? '');
  const [motivo, definirMotivo] = useState('');
  const [indicioFraude, definirIndicioFraude] = useState(false);
  const [erro, definirErro] = useState('');
  const [aberta, definirAberta] = useState<Contestacao>();
  const [detalhadas, definirDetalhadas] = useState<string[]>([]);

  const contestacoes = lista.resultado.projecoes;

  function alternar(protocolo: string) {
    definirDetalhadas((atuais) =>
      atuais.includes(protocolo) ? atuais.filter((p) => p !== protocolo) : [...atuais, protocolo],
    );
  }

  const abertura = useMutation({
    mutationFn: () =>
      contestacaoApi.abrir({ tipo: 'COMPRA_CARTAO', referencia, motivo, indicioFraude }),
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
        Você pode contestar uma compra do cartão até {dados.prazoContestacaoDias} dias depois dela.
        A resposta vem em até {dados.prazoAnaliseDiasUteis} dias úteis, e a compra fica fora da
        cobrança até a decisão.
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
          <h2>Contestar uma compra</h2>
          {dados.contestaveis.length === 0 ? (
            <div className={estilos['vazio']}>
              Nenhuma compra nos últimos {dados.prazoContestacaoDias} dias.
            </div>
          ) : (
            <>
              <label>
                Compra
                <select value={referencia} onChange={(e) => definirReferencia(e.target.value)}>
                  <option value="">Escolha a compra</option>
                  {dados.contestaveis.map((c) => (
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
                Numa compra do cartão, a cobrança já fica suspensa. O bloqueio cautelar do valor
                vale para transações da conta.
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
              {formatarData(aberta.prazoResposta)}. A compra saiu da cobrança até a decisão.
            </p>
          )}
          <div className={estilos['acoes']}>
            <button type="submit" disabled={abertura.isPending || !referencia}>
              {abertura.isPending ? 'Abrindo…' : 'Abrir contestação'}
            </button>
          </div>
        </form>

        <section className={estilos['cartao']} aria-label="Avisos">
          <h2>Avisos</h2>
          {dados.notificacoes.length === 0 ? (
            <div className={estilos['vazio']}>Nenhum aviso.</div>
          ) : (
            <ul className={estilos['avisos']}>
              {dados.notificacoes.map((n, indice) => (
                <li key={indice}>
                  <time>{formatarDataHora(n.momento)}</time>
                  {n.mensagem}
                </li>
              ))}
            </ul>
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
                  <th>Compra</th>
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

      <Relogio />
    </main>
  );
}
