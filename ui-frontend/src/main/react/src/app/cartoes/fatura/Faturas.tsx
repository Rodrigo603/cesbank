import { useSuspenseQuery } from '@tanstack/react-query';
import { Fragment, useState } from 'react';
import { Link } from 'react-router';
import { Relogio } from '../../demonstracao/Relogio';
import estilos from '../cartoes.module.css';
import { formatarCiclo, formatarData, formatarDataHora, formatarMoeda } from '../formatacao';
import {
  consultaFaturas,
  consultaFaturasFechadas,
  type Fatura,
  type LancamentoFatura,
  type SituacaoFatura,
} from './fatura.api';
import { PagarFatura } from './PagarFatura';
export { carregarFaturas as loader } from './fatura.api';

const SITUACOES: Record<SituacaoFatura, string> = {
  ABERTA: 'Aberta',
  FECHADA: 'Fechada',
  PAGA: 'Paga',
  PAGA_PARCIALMENTE: 'Paga parcialmente',
  EM_ATRASO: 'Em atraso',
};

function classeSituacao(situacao: SituacaoFatura) {
  if (situacao === 'PAGA') return `${estilos['estado']} ${estilos['ativo']}`;
  if (situacao === 'EM_ATRASO') return `${estilos['estado']} ${estilos['inativo']}`;
  return estilos['estado'];
}

const FORMAS = { TOTAL: 'total', MINIMO: 'mínimo', PARCIAL: 'parcial' } as const;

function Pagamentos({ fatura }: { fatura: Fatura }) {
  if (fatura.pagamentos.length === 0 && fatura.saldoTransferido === null) {
    return null;
  }
  return (
    <>
      <h3 className={estilos['subtitulo']}>Pagamentos</h3>
      <ul className={estilos['historico']}>
        {fatura.pagamentos.map((p, indice) => (
          <li key={indice}>
            {formatarMoeda(p.valor)} ({FORMAS[p.forma]}) em {formatarDataHora(p.momentoRegistro)}:{' '}
            {p.momentoLiquidacao
              ? `liquidado em ${formatarData(p.momentoLiquidacao)}`
              : `em processamento, liquida em ${formatarData(p.dataPrevistaLiquidacao)}`}
          </li>
        ))}
        {fatura.saldoTransferido !== null && (
          <li>
            {formatarMoeda(fatura.saldoTransferido)} sem pagar levados para a fatura seguinte, com
            juros do rotativo
          </li>
        )}
      </ul>
    </>
  );
}

function Lancamentos({ lancamentos, vazio }: { lancamentos: LancamentoFatura[]; vazio: string }) {
  if (lancamentos.length === 0) {
    return <div className={estilos['vazio']}>{vazio}</div>;
  }
  return (
    <div className={estilos['rolagem']}>
      <table>
        <thead>
          <tr>
            <th>Data</th>
            <th>Descrição</th>
            <th className={estilos['numero']}>Valor</th>
          </tr>
        </thead>
        <tbody>
          {lancamentos.map((l, indice) => (
            <tr key={indice}>
              <td>{formatarData(l.data)}</td>
              <td>
                {l.descricao}
                {l.suspenso && (
                  <span className={`${estilos['estado']} ${estilos['etiqueta']}`}>
                    em contestação, fora da cobrança
                  </span>
                )}
              </td>
              <td className={estilos['numero']}>{formatarMoeda(l.valor)}</td>
            </tr>
          ))}
        </tbody>
      </table>
    </div>
  );
}

/** F011, RN001, RN002, RN004, RN011 e RN012: a fatura aberta e as fechadas, com lançamentos e histórico. */
export function Faturas() {
  const { data: dados } = useSuspenseQuery(consultaFaturas);
  const { data: lista } = useSuspenseQuery(consultaFaturasFechadas);
  const [abertas, definirAbertas] = useState<string[]>([]);

  function alternar(identificador: string) {
    definirAbertas((atuais) =>
      atuais.includes(identificador)
        ? atuais.filter((id) => id !== identificador)
        : [...atuais, identificador],
    );
  }

  const cartao = dados.cartoes[0];
  const aberta = dados.abertas[0];
  const fechadas = lista.resultado.projecoes;
  const emCobranca = fechadas.filter(
    (f) =>
      f.saldoTransferido === null &&
      (Number(f.valorAPagar) > 0 || Number(f.valorEmProcessamento) > 0),
  );

  return (
    <main className={estilos['tela']}>
      <h1>Faturas</h1>
      <p>
        A fatura fecha no dia 25 e vence no dia 10 do mês seguinte. Até o fechamento você acompanha
        a prévia; depois dele, a fatura fica disponível com todos os lançamentos.
      </p>
      <nav className={estilos['navegacao']}>
        <Link to="/inicio">Início</Link>
        <Link to="/cartoes/compra-cartao/compra">Compras no cartão</Link>
      </nav>

      {!cartao || !aberta ? (
        <div className={estilos['vazio']}>Você ainda não tem cartão de crédito.</div>
      ) : (
        <section className={estilos['limite']} aria-label="Fatura aberta">
          <span>Fatura aberta de {formatarCiclo(aberta.ciclo)}, total parcial</span>
          <strong className={estilos['destaque']}>{formatarMoeda(aberta.valorTotal)}</strong>
          <dl className={estilos['composicao']}>
            <div>
              <dt>Fecha em</dt>
              <dd>{formatarData(aberta.dataFechamento)}</dd>
            </div>
            <div>
              <dt>Vence em</dt>
              <dd>{formatarData(aberta.dataVencimento)}</dd>
            </div>
            <div>
              <dt>Limite disponível</dt>
              <dd>{formatarMoeda(cartao.limiteDisponivel)}</dd>
            </div>
            <div>
              <dt>Situação</dt>
              <dd>
                <span className={classeSituacao(aberta.situacao)}>
                  {SITUACOES[aberta.situacao]}
                </span>
              </dd>
            </div>
          </dl>
          <h2 className={estilos['subtitulo']}>O que vai entrar nesta fatura</h2>
          <Lancamentos
            lancamentos={aberta.lancamentos}
            vazio="Nenhuma compra ou parcela neste ciclo até agora."
          />
        </section>
      )}

      {cartao?.situacao === 'BLOQUEADO' && fechadas.some((f) => f.bloqueouCartao) && (
        <p role="alert" className={estilos['erro']}>
          Seu cartão está bloqueado para novas compras porque uma fatura passou de 5 dias de atraso.
          Ele volta a funcionar quando o pagamento de ao menos o mínimo for liquidado.
        </p>
      )}

      {emCobranca.map((f) => (
        <PagarFatura key={f.identificador} fatura={f} />
      ))}

      <section className={estilos['cartao']} aria-label="Faturas fechadas">
        <h2>Faturas fechadas</h2>
        {fechadas.length === 0 ? (
          <div className={estilos['vazio']}>
            Nenhuma fatura fechada ainda. A primeira fica disponível depois do dia 25.
          </div>
        ) : (
          <div className={estilos['rolagem']}>
            <table>
              <thead>
                <tr>
                  <th>Fatura</th>
                  <th>Vencimento</th>
                  <th className={estilos['numero']}>Total</th>
                  <th className={estilos['numero']}>Mínimo</th>
                  <th className={estilos['numero']}>Pago</th>
                  <th>Situação</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {fechadas.map((f) => {
                  const detalhada = abertas.includes(f.identificador);
                  return (
                    <Fragment key={f.identificador}>
                      <tr>
                        <td>{formatarCiclo(f.ciclo)}</td>
                        <td>{formatarData(f.dataVencimento)}</td>
                        <td className={estilos['numero']}>{formatarMoeda(f.valorTotal)}</td>
                        <td className={estilos['numero']}>
                          {f.valorMinimo === null ? '' : formatarMoeda(f.valorMinimo)}
                        </td>
                        <td className={estilos['numero']}>{formatarMoeda(f.valorPago)}</td>
                        <td>
                          <span className={classeSituacao(f.situacao)}>
                            {SITUACOES[f.situacao]}
                          </span>
                        </td>
                        <td>
                          <button
                            type="button"
                            className={estilos['ligacao']}
                            aria-expanded={detalhada}
                            onClick={() => alternar(f.identificador)}
                          >
                            {detalhada ? 'Ocultar' : 'Ver lançamentos'}
                          </button>
                        </td>
                      </tr>
                      {detalhada && (
                        <tr className={estilos['detalhe']}>
                          <td colSpan={7}>
                            <p>
                              Disponível desde {formatarData(f.dataDisponibilizacao)},{' '}
                              {f.diasAntecedencia} dias antes do vencimento.
                            </p>
                            <Lancamentos
                              lancamentos={f.lancamentos}
                              vazio="Fatura sem lançamentos."
                            />
                            <Pagamentos fatura={f} />
                            <h3 className={estilos['subtitulo']}>Histórico da situação</h3>
                            <ul className={estilos['historico']}>
                              {f.historico.map((m, indice) => (
                                <li key={indice}>
                                  {SITUACOES[m.situacao]} em {formatarDataHora(m.momento)}, por{' '}
                                  {m.responsavel}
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
