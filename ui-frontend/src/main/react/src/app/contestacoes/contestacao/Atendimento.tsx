import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { mensagemErro } from '../../../d5';
import { formatarData, formatarDataHora, formatarMoeda } from '../../cartoes/formatacao';
import { Relogio } from '../../demonstracao/Relogio';
import estilos from '../contestacoes.module.css';
import {
  atualizarContestacoes,
  consultaAtendimento,
  consultaMinhasContestacoes,
  contestacaoApi,
  type Contestacao,
  type DadosAtendimento,
  type MotivoDevolucao,
  type SituacaoContestacao,
} from './contestacao.api';
export { carregarAtendimento as loader } from './contestacao.api';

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

/** Uma ocorrência com as ações que o analista pode tomar na situação atual (F012, RN006 a RN009). */
function Ocorrencia({ contestacao, dados }: { contestacao: Contestacao; dados: DadosAtendimento }) {
  const c = contestacao;
  const [erro, definirErro] = useState('');
  const [justificativaProrrogacao, definirJustificativaProrrogacao] = useState('');
  const [procedente, definirProcedente] = useState(true);
  const [motivo, definirMotivo] = useState<MotivoDevolucao>('MD06');
  const [valor, definirValor] = useState(String(c.objeto.valor));
  const [justificativa, definirJustificativa] = useState('');

  const acao = useMutation({
    mutationFn: (executar: () => Promise<Contestacao>) => executar(),
    onMutate: () => definirErro(''),
    onSuccess: () => atualizarContestacoes(),
    onError: (e) => definirErro(mensagemErro(e)),
  });

  const emAndamento = c.situacao === 'ABERTA' || c.situacao === 'EM_ANALISE';
  const vencida = emAndamento && dados.hoje > c.prazoResposta;

  return (
    <section className={estilos['cartao']} aria-label={`Ocorrência ${c.protocolo}`}>
      <h2>
        Ocorrência {c.protocolo}{' '}
        <span className={classeSituacao(c.situacao)}>{SITUACOES[c.situacao]}</span>
      </h2>
      <dl className={estilos['composicao']}>
        <div>
          <dt>Cliente</dt>
          <dd>{c.cliente}</dd>
        </div>
        <div>
          <dt>
            {c.objeto.tipo === 'COMPRA_CARTAO' ? 'Compra contestada' : 'Transferência contestada'}
          </dt>
          <dd>{c.objeto.descricao}</dd>
        </div>
        <div>
          <dt>Valor</dt>
          <dd>{formatarMoeda(c.objeto.valor)}</dd>
        </div>
        <div>
          <dt>Resposta até</dt>
          <dd>
            {formatarData(c.prazoResposta)}
            {c.prorrogada && ' (prorrogado)'}
            {vencida && (
              <span className={`${estilos['estado']} ${estilos['inativo']}`}> vencido</span>
            )}
          </dd>
        </div>
      </dl>
      <p>
        Motivo do cliente: {c.motivo}
        {c.indicioFraude && ' (com suspeita de fraude)'}
      </p>
      {c.bloqueio && (
        <p className={estilos['aviso']}>
          Bloqueio cautelar de {formatarMoeda(c.bloqueio.valor)} na conta que recebeu, desde{' '}
          {formatarDataHora(c.bloqueio.bloqueadoEm)}.
          {c.bloqueio.liberadoEm && ` Liberado em ${formatarDataHora(c.bloqueio.liberadoEm)}.`}
        </p>
      )}
      {c.devolucao && (
        <p className={estilos['sucesso']}>
          Devolução de {formatarMoeda(c.devolucao.valor)} ({c.devolucao.motivo}): iniciar até{' '}
          {formatarDataHora(c.devolucao.iniciarAte)}, efetivar até{' '}
          {formatarDataHora(c.devolucao.efetivarAte)}.{' '}
          {c.devolucao.efetivadaEm
            ? `Efetivada em ${formatarDataHora(c.devolucao.efetivadaEm)} ${
                c.objeto.tipo === 'COMPRA_CARTAO' ? 'como crédito na fatura' : 'na conta do cliente'
              }.`
            : c.objeto.tipo === 'COMPRA_CARTAO'
              ? 'Ainda não efetivada.'
              : 'A rotina do sistema debita a conta que recebeu e credita a do cliente em até um minuto.'}
        </p>
      )}

      {c.situacao === 'ABERTA' && (
        <div className={estilos['acoes']}>
          <button
            type="button"
            disabled={acao.isPending}
            onClick={() => acao.mutate(() => contestacaoApi.iniciarAnalise(c.protocolo))}
          >
            Iniciar análise
          </button>
        </div>
      )}

      {emAndamento && !c.prorrogada && (
        <div className={estilos['acoes']}>
          <input
            aria-label="Justificativa da prorrogação"
            placeholder="Justificativa da prorrogação"
            value={justificativaProrrogacao}
            onChange={(e) => definirJustificativaProrrogacao(e.target.value)}
          />
          <button
            type="button"
            className={estilos['secundario']}
            disabled={acao.isPending}
            onClick={() =>
              acao.mutate(() => contestacaoApi.prorrogar(c.protocolo, justificativaProrrogacao))
            }
          >
            Prorrogar por 10 dias úteis
          </button>
        </div>
      )}

      {c.situacao === 'EM_ANALISE' && (
        <form
          noValidate
          onSubmit={(e) => {
            e.preventDefault();
            acao.mutate(() =>
              contestacaoApi.decidir(
                c.protocolo,
                procedente ? { procedente, motivo, valor } : { procedente, justificativa },
              ),
            );
          }}
        >
          <h3 className={estilos['subtitulo']}>Decisão</h3>
          <fieldset className={estilos['formas']}>
            <legend>Resultado</legend>
            <label className={estilos['opcao']}>
              <input
                type="radio"
                name={`decisao-${c.protocolo}`}
                checked={procedente}
                onChange={() => definirProcedente(true)}
              />
              Procedente, com devolução
            </label>
            <label className={estilos['opcao']}>
              <input
                type="radio"
                name={`decisao-${c.protocolo}`}
                checked={!procedente}
                onChange={() => definirProcedente(false)}
              />
              Improcedente
            </label>
          </fieldset>
          {procedente ? (
            <div className={estilos['campos']}>
              <label>
                Motivo da devolução
                <select
                  value={motivo}
                  onChange={(e) => definirMotivo(e.target.value as MotivoDevolucao)}
                >
                  {dados.motivos.map((m) => (
                    <option key={m.codigo} value={m.codigo}>
                      {m.codigo}: {m.descricao}
                    </option>
                  ))}
                </select>
              </label>
              <label>
                Valor da devolução (R$)
                <input
                  inputMode="decimal"
                  value={valor}
                  onChange={(e) => definirValor(e.target.value)}
                />
              </label>
            </div>
          ) : (
            <label>
              Justificativa
              <textarea
                value={justificativa}
                maxLength={500}
                onChange={(e) => definirJustificativa(e.target.value)}
              />
            </label>
          )}
          <div className={estilos['acoes']}>
            <button type="submit" disabled={acao.isPending}>
              Registrar decisão
            </button>
          </div>
        </form>
      )}

      {(c.situacao === 'PROCEDENTE' || c.situacao === 'IMPROCEDENTE') && (
        <div className={estilos['acoes']}>
          <button
            type="button"
            disabled={acao.isPending}
            onClick={() => acao.mutate(() => contestacaoApi.encerrar(c.protocolo))}
          >
            Encerrar ocorrência
          </button>
        </div>
      )}

      {erro && (
        <p role="alert" className={estilos['erro']}>
          {erro}
        </p>
      )}

      <h3 className={estilos['subtitulo']}>Histórico</h3>
      <ul className={estilos['historico']}>
        {c.historico.map((m, indice) => (
          <li key={indice}>
            {SITUACOES[m.situacao]} em {formatarDataHora(m.momento)}, por {m.responsavel}
            {m.detalhe && `: ${m.detalhe}`}
          </li>
        ))}
        {c.justificativaProrrogacao && <li>Prorrogada: {c.justificativaProrrogacao}</li>}
      </ul>
    </section>
  );
}

/** F012, RN006 a RN009: a fila de ocorrências do analista. */
export function Atendimento() {
  const { data: dados } = useSuspenseQuery(consultaAtendimento);
  const { data: lista } = useSuspenseQuery(consultaMinhasContestacoes);
  const [mostrarEncerradas, definirMostrarEncerradas] = useState(false);
  const ocorrencias = lista.resultado.projecoes.filter(
    (c) => mostrarEncerradas || c.situacao !== 'ENCERRADA',
  );

  return (
    <main className={estilos['tela']}>
      <h1>Atendimento</h1>
      <p>
        Ocorrências de contestação dos clientes. A resposta é devida em até 10 dias úteis da
        abertura, com uma única prorrogação justificada.
      </p>
      <label className={estilos['marcacao']}>
        <input
          type="checkbox"
          checked={mostrarEncerradas}
          onChange={(e) => definirMostrarEncerradas(e.target.checked)}
        />
        Mostrar as encerradas
      </label>
      {ocorrencias.length === 0 ? (
        <div className={estilos['vazio']}>Nenhuma ocorrência pendente.</div>
      ) : (
        ocorrencias.map((c) => <Ocorrencia key={c.protocolo} contestacao={c} dados={dados} />)
      )}
      <Relogio />
    </main>
  );
}
