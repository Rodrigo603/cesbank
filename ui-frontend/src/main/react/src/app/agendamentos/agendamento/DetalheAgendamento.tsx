import { useState } from 'react';
import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { Link, useParams } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import { baseTransferencia } from '../../operacoesbancarias/transferencia/transferencia.api';
import {
  consultaDetalhe,
  agendamentoApi,
  atualizarAgendamentos,
  baseAgendamento,
  reais,
  nomesFrequencia,
  nomesTipo,
  dataBrasileira,
} from './agendamento.api';
import estilos from './agendamento.module.css';

function destinoExibido(destino: string) {
  const pix = /^f2:pix:[^:]+:(.+)$/.exec(destino);
  const conta = /^f2:conta:([^:]+):([^:]+):([^:]+)$/.exec(destino);
  if (pix) return pix[1];
  if (conta) return `ISPB ${conta[1]} · Agência ${conta[2]} · Conta ${conta[3]}`;
  return destino;
}

export const loader = ({ params }: { params: Record<string, string | undefined> }) =>
  clienteConsultas.ensureQueryData(consultaDetalhe(params['identificador']!));
export function DetalheAgendamento() {
  const id = useParams()['identificador']!;
  const { data } = useSuspenseQuery(consultaDetalhe(id));
  const { publicar } = useNotificacoes();
  const [confirmacao, confirmar] = useState<{
    tipo: 'encerrar' | 'cancelar';
    ocorrencia?: string;
  }>();
  const [filtro, filtrar] = useState('TODAS');
  const [inicio, inicioEm] = useState('');
  const [fim, fimEm] = useState('');
  const [destino, paraDestino] = useState('');
  const acao = useMutation({
    mutationFn: async () => {
      if (confirmacao?.tipo === 'encerrar') await agendamentoApi.encerrar(id);
      else if (confirmacao?.ocorrencia) await agendamentoApi.cancelar(id, confirmacao.ocorrencia);
    },
    onSuccess: async () => {
      confirmar(undefined);
      await atualizarAgendamentos();
      publicar('sucesso', 'Agendamento atualizado');
    },
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  const intervaloInvalido = !!inicio && !!fim && inicio > fim;
  const exibidas = data.ocorrencias.filter(
    (o) =>
      (filtro === 'TODAS' || o.situacao === filtro) &&
      (!inicio || o.execucao >= inicio) &&
      (!fim || o.execucao <= fim) &&
      (!destino || o.destino === destino),
  );
  return (
    <main className={estilos['tela']}>
      <h1>Agendamento {id}</h1>
      <nav className={estilos['acoes']}>
        <Link to={baseAgendamento + '/pesquisa'}>Meus agendamentos</Link>
        {!data.encerrado && (
          <button onClick={() => confirmar({ tipo: 'encerrar' })}>Encerrar série</button>
        )}
      </nav>
      <p>
        Conta {data.conta} · {nomesFrequencia[data.frequencia]} ·{' '}
        {data.encerrado ? 'Encerrada' : 'Registrada'}
      </p>
      <p>Dias não úteis: dia útil {data.diaUtilAnterior ? 'anterior' : 'seguinte'}.</p>
      {confirmacao && (
        <section className={estilos['cartao']} aria-label="Confirmar cancelamento">
          <p>
            {confirmacao.tipo === 'encerrar'
              ? 'Encerrar a série e cancelar suas ocorrências futuras? A ocorrência do dia e o histórico serão preservados.'
              : 'Cancelar esta ocorrência futura?'}
          </p>
          <div className={estilos['acoes']}>
            <button disabled={acao.isPending} onClick={() => acao.mutate()}>
              Confirmar
            </button>
            <button disabled={acao.isPending} onClick={() => confirmar(undefined)}>
              Voltar
            </button>
          </div>
        </section>
      )}
      {acao.isError && <p role="alert">{mensagemErro(acao.error)}</p>}
      <section className={estilos['cartao']} aria-label="Filtros do histórico">
        <h2>Ocorrências e histórico</h2>
        <div className={estilos['filtros']}>
          <label>
            Situação
            <select value={filtro} onChange={(e) => filtrar(e.target.value)}>
              <option value="TODAS">Todas</option>
              {['PENDENTE', 'EXECUTADA', 'FALHADA', 'CANCELADA'].map((s) => (
                <option key={s}>{s}</option>
              ))}
            </select>
          </label>
          <label>
            Destinatário
            <select value={destino} onChange={(e) => paraDestino(e.target.value)}>
              <option value="">Todos</option>
              {[...new Set(data.ocorrencias.map((o) => o.destino))].map((d) => (
                <option key={d} value={d}>{destinoExibido(d)}</option>
              ))}
            </select>
          </label>
          <label>
            Data inicial
            <input type="date" value={inicio} onChange={(e) => inicioEm(e.target.value)} />
          </label>
          <label>
            Data final
            <input type="date" value={fim} onChange={(e) => fimEm(e.target.value)} />
          </label>
        </div>
        {intervaloInvalido && (
          <p role="alert">A data inicial deve ser anterior ou igual à final.</p>
        )}
        {!intervaloInvalido && exibidas.length === 0 && (
          <p>Nenhuma ocorrência para estes filtros.</p>
        )}
        {!intervaloInvalido && (
          <div className={estilos['rolagem']}>
            <table>
              <thead>
                <tr>
                  <th>Data</th>
                  <th>Destino</th>
                  <th>Valor</th>
                  <th>Situação</th>
                  <th>Ações</th>
                </tr>
              </thead>
              <tbody>
                {exibidas.map((o) => (
                  <tr key={o.identificador}>
                    <td>
                      {dataBrasileira(o.execucao)}
                      {o.nominal !== o.execucao && (
                        <small>Nominal: {dataBrasileira(o.nominal)}</small>
                      )}
                    </td>
                    <td>
                      {nomesTipo[o.tipo]}
                      <small>{destinoExibido(o.destino)}</small>
                    </td>
                    <td>{reais(o.valor)}</td>
                    <td>
                      {o.situacao}
                      <small>{o.tentativas.length} tentativa(s)</small>
                      {o.transacao && <small>Transação: {o.transacao}</small>}
                      {o.situacao === 'FALHADA' && (
                        <small>
                          {o.avisoConfirmado ? 'Aviso entregue ao provedor' : 'Aviso pendente'}
                        </small>
                      )}
                      {o.tentativas.length > 0 && (
                        <details>
                          <summary>Tentativas</summary>
                          {o.tentativas.map((t, i) => (
                            <p key={i}>
                              {new Date(t.instante).toLocaleString('pt-BR', {
                                timeZone: 'America/Sao_Paulo',
                              })}
                              : {t.motivo}
                            </p>
                          ))}
                        </details>
                      )}
                    </td>
                    <td>
                      {o.situacao === 'EXECUTADA' && o.transacao && o.tipo !== 'BOLETO' && (
                        <Link to={`${baseTransferencia}/${encodeURIComponent(o.transacao)}/visualizacao`}>
                          Ver comprovante
                        </Link>
                      )}
                      {o.situacao !== 'EXECUTADA' && (
                        <>
                          <Link
                            to={
                              baseAgendamento +
                              '/' +
                              id +
                              '/ocorrencia/' +
                              o.identificador +
                              '/alteracao'
                            }
                          >
                            Editar
                          </Link>
                          {o.execucao > data.hoje && o.situacao !== 'CANCELADA' && (
                            <button
                              onClick={() =>
                                confirmar({ tipo: 'cancelar', ocorrencia: o.identificador })
                              }
                            >
                              Cancelar
                            </button>
                          )}
                        </>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </main>
  );
}
