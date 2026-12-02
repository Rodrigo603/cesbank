import { useQuery } from '@tanstack/react-query';
import { useEffect, useRef, useState } from 'react';
import { formatarValor } from '../../operacoesbancarias/transferencia/transferencia.api';
import estilos from '../investimento.module.css';
import {
  compararValores,
  consultaMercado,
  formatarData,
  formatarHora,
  formatarPercentual,
  INTERVALO_MERCADO,
} from './aplicacao.api';

type Movimento = 'sobe' | 'desce';

export function PainelMercado() {
  const { data, isError, isFetching, dataUpdatedAt, refetch } = useQuery(consultaMercado);
  const [agora, setAgora] = useState(() => Date.now());
  const anteriores = useRef<Record<string, string>>({});
  const [movimentos, setMovimentos] = useState<Record<string, Movimento>>({});

  useEffect(() => {
    const relogio = setInterval(() => setAgora(Date.now()), 1000);
    return () => clearInterval(relogio);
  }, []);

  useEffect(() => {
    if (!data) return;
    const mudaram: Record<string, Movimento> = {};
    for (const c of data.cotacoes) {
      const antes = anteriores.current[c.codigo];
      if (antes !== undefined && antes !== c.preco)
        mudaram[c.codigo] = compararValores(c.preco, antes) > 0 ? 'sobe' : 'desce';
      anteriores.current[c.codigo] = c.preco;
    }
    if (Object.keys(mudaram).length === 0) return;
    setMovimentos(mudaram);
    const apagar = setTimeout(() => setMovimentos({}), 1600);
    return () => clearTimeout(apagar);
  }, [data]);

  const restante = dataUpdatedAt
    ? Math.max(0, Math.ceil((dataUpdatedAt + INTERVALO_MERCADO - agora) / 1000))
    : 0;
  const usandoReserva =
    !!data && (data.cotacoes.some((c) => c.reserva) || data.indicadores.some((i) => i.fonte.startsWith('Reserva')));

  return (
    <section className={estilos['mercado']} aria-labelledby="titulo-mercado">
      <div className={estilos['mercadoTopo']}>
        <div className={estilos['mercadoTitulo']}>
          <h2 id="titulo-mercado">Mercado agora</h2>
          {isError ? (
            <span className={estilos['seloReserva']}>Sem conexão</span>
          ) : usandoReserva ? (
            <span className={estilos['seloReserva']}>Parte em valor de reserva</span>
          ) : (
            <span className={estilos['aoVivo']}>
              <span className={estilos['pulso']} aria-hidden="true" />
              Ao vivo
            </span>
          )}
        </div>
        <div className={estilos['mercadoRelogio']} aria-live="polite">
          {isFetching ? (
            <span>Atualizando…</span>
          ) : dataUpdatedAt ? (
            <span>
              Atualizado às {new Date(dataUpdatedAt).toLocaleTimeString('pt-BR')} · próxima em{' '}
              <b>{restante} s</b>
            </span>
          ) : (
            <span>Consultando o mercado…</span>
          )}
          <button
            type="button"
            className={estilos['botaoLink']}
            onClick={() => void refetch()}
            disabled={isFetching}
          >
            Atualizar agora
          </button>
        </div>
      </div>
      <div className={estilos['progressoMercado']} aria-hidden="true">
        <div
          style={{ width: `${((INTERVALO_MERCADO / 1000 - restante) / (INTERVALO_MERCADO / 1000)) * 100}%` }}
        />
      </div>

      {data && (
        <>
          <div className={estilos['indicadores']}>
            {data.indicadores.map((i) => (
              <div key={i.nome} className={estilos['indicador']}>
                <span className={estilos['rotuloMercado']}>{i.nome}</span>
                <b>
                  {formatarPercentual(i.valor)}
                  {i.unidade}
                </b>
                <small>
                  {i.fonte} · publicado em {formatarData(i.data)}
                </small>
              </div>
            ))}
          </div>
          <div className={estilos['cotacoes']}>
            {data.cotacoes.map((c) => {
              const negativa = c.variacaoPercentual.startsWith('-');
              const zerada = compararValores(c.variacaoPercentual, '0') === 0;
              const movimento = movimentos[c.codigo];
              return (
                <div
                  key={c.codigo}
                  className={[
                    estilos['ticker'],
                    movimento ? estilos[movimento === 'sobe' ? 'piscaSobe' : 'piscaDesce'] : '',
                  ].join(' ')}
                >
                  <div className={estilos['tickerTopo']}>
                    <b>{c.codigo}</b>
                    {c.reserva && <span className={estilos['seloReserva']}>reserva</span>}
                  </div>
                  <span className={estilos['preco']}>{formatarValor(c.preco)}</span>
                  <span
                    className={
                      zerada ? estilos['variacaoNeutra'] : negativa ? estilos['negativo'] : estilos['positivo']
                    }
                  >
                    {zerada ? '■' : negativa ? '▼' : '▲'} {formatarPercentual(c.variacaoPercentual)}% hoje
                  </span>
                  <small>
                    {c.reserva ? 'valor fixo' : `cotação das ${formatarHora(c.atualizadoEm)} · ${c.fonte}`}
                  </small>
                </div>
              );
            })}
          </div>
          <p className={estilos['notaMercado']}>
            CDI e IPCA vêm do Banco Central e mudam quando são publicados. As cotações vêm da
            brapi.dev durante o pregão da B3; fora dele, vale o último fechamento. Corretagem por
            ordem: {formatarValor(data.corretagem)}.
          </p>
        </>
      )}
    </section>
  );
}
