import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import type { LoaderFunctionArgs } from 'react-router';
import { Link, useParams } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import {
  formatarValor,
  normalizarValor,
} from '../../operacoesbancarias/transferencia/transferencia.api';
import estilos from '../investimento.module.css';
import { nomesTipoAtivo } from '../produtoinvestimento/produto.api';
import type { PedidoResgate, Simulacao } from './aplicacao.api';
import {
  aplicacaoApi,
  atualizarInvestimentos,
  baseAplicacao,
  consultaVisualizacao,
  nomesSituacao,
} from './aplicacao.api';
import { Resultado } from './Investimentos';

export const loader = ({ params }: LoaderFunctionArgs) =>
  clienteConsultas.ensureQueryData(consultaVisualizacao(params['identificador'] ?? ''));

const data = (texto: string) => texto.split('-').reverse().join('/');

export function DetalheAplicacao() {
  const { identificador = '' } = useParams();
  const { data: a } = useSuspenseQuery(consultaVisualizacao(identificador));
  const { publicar } = useNotificacoes();
  const [simulada, setSimulada] = useState<{ pedido: PedidoResgate; simulacao: Simulacao } | null>(
    null,
  );
  const acao = a.tipoAtivo === 'ACAO';
  const { register, handleSubmit } = useForm<{ quanto: string }>({ defaultValues: { quanto: '' } });
  const pedidoDe = (quanto: string): PedidoResgate => {
    const texto = quanto.trim();
    if (!texto) return {};
    return acao
      ? { quantidade: Number(texto) }
      : { valor: { valor: normalizarValor(texto) ?? texto, moeda: 'BRL' } };
  };
  const simular = useMutation({
    mutationFn: (pedido: PedidoResgate) =>
      aplicacaoApi.simular(identificador, pedido).then((s) => ({ pedido, simulacao: s })),
    onSuccess: setSimulada,
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  const resgatar = useMutation({
    mutationFn: (pedido: PedidoResgate) => aplicacaoApi.resgatar(identificador, pedido),
    onSuccess: async (s) => {
      setSimulada(null);
      await atualizarInvestimentos();
      publicar('sucesso', 'Resgate de ' + formatarValor(s.valorLiquido) + ' creditado na conta');
    },
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  const encerrada = a.situacao === 'RESGATADA';
  return (
    <main className={estilos['tela']}>
      <h1>
        {nomesTipoAtivo[a.tipoAtivo]}
        {a.codigoNegociacao && ` ${a.codigoNegociacao}`}
      </h1>
      <Link to={baseAplicacao + '/pesquisa'}>Meus investimentos</Link>
      <section className={estilos['cartao']}>
        <dl className={estilos['dados']}>
          <dt>Situação</dt>
          <dd>{nomesSituacao[a.situacao]}</dd>
          <dt>Data da aplicação</dt>
          <dd>{data(a.dataAplicacao)}</dd>
          {a.carenciaAte && (
            <>
              <dt>Resgate liberado a partir de</dt>
              <dd>{data(a.carenciaAte)}</dd>
            </>
          )}
          <dt>Valor aplicado</dt>
          <dd>{formatarValor(a.valorAplicado)}</dd>
          {acao ? (
            <>
              <dt>Quantidade</dt>
              <dd>{a.quantidade}</dd>
              <dt>Preço médio</dt>
              <dd>{a.precoMedio && formatarValor(a.precoMedio)}</dd>
              <dt>Cotação atual</dt>
              <dd>{a.cotacao && formatarValor(a.cotacao)}</dd>
            </>
          ) : (
            <>
              <dt>Saldo apurado em {data(a.apuradoAte)}</dt>
              <dd>{formatarValor(a.saldo)}</dd>
            </>
          )}
        </dl>
      </section>
      {!encerrada && (
        <section className={estilos['cartao']} aria-labelledby="titulo-resgate">
          <h2 id="titulo-resgate">{acao ? 'Vender ações' : 'Resgatar'}</h2>
          <form noValidate onSubmit={handleSubmit((d) => simular.mutate(pedidoDe(d.quanto)))}>
            <fieldset className={estilos['campos']} disabled={simular.isPending}>
              <label>
                {acao ? 'Quantidade (vazio = todas)' : 'Valor em R$ (vazio = total)'}
                <input inputMode={acao ? 'numeric' : 'decimal'} {...register('quanto')} />
              </label>
            </fieldset>
            <div className={estilos['acoes']}>
              <button type="submit" className={estilos['secundario']}>
                Simular
              </button>
            </div>
          </form>
          {simulada && (
            <>
              <dl className={estilos['dados']}>
                <dt>Valor bruto</dt>
                <dd>{formatarValor(simulada.simulacao.valorBruto)}</dd>
                <dt>{acao ? 'Resultado' : 'Rendimento'}</dt>
                <dd>
                  <Resultado valor={simulada.simulacao.resultado} />
                </dd>
                {!acao && (
                  <>
                    <dt>IR ({simulada.simulacao.aliquotaIr}%)</dt>
                    <dd>{formatarValor(simulada.simulacao.impostoRenda)}</dd>
                    <dt>IOF ({simulada.simulacao.aliquotaIof}%)</dt>
                    <dd>{formatarValor(simulada.simulacao.iof)}</dd>
                  </>
                )}
                {acao && (
                  <>
                    <dt>Corretagem</dt>
                    <dd>{formatarValor(simulada.simulacao.custos)}</dd>
                  </>
                )}
                <dt>Valor líquido</dt>
                <dd>
                  <strong>{formatarValor(simulada.simulacao.valorLiquido)}</strong>
                </dd>
                <dt>Dias desde a aplicação</dt>
                <dd>{simulada.simulacao.diasDecorridos}</dd>
              </dl>
              <div className={estilos['acoes']}>
                <button
                  type="button"
                  disabled={resgatar.isPending}
                  onClick={() => resgatar.mutate(simulada.pedido)}
                >
                  Confirmar {acao ? 'venda' : 'resgate'}
                </button>
              </div>
            </>
          )}
        </section>
      )}
      {a.resgates.length > 0 && (
        <section className={estilos['cartao']} aria-labelledby="titulo-historico">
          <h2 id="titulo-historico">Resgates</h2>
          <table className={estilos['tabela']}>
            <thead>
              <tr>
                <th>Data</th>
                <th className={estilos['valor']}>Bruto</th>
                <th className={estilos['valor']}>IR</th>
                <th className={estilos['valor']}>IOF</th>
                <th className={estilos['valor']}>Custos</th>
                <th className={estilos['valor']}>Líquido</th>
              </tr>
            </thead>
            <tbody>
              {a.resgates.map((r, i) => (
                <tr key={i}>
                  <td>{data(r.data)}</td>
                  <td className={estilos['valor']}>{formatarValor(r.valorBruto)}</td>
                  <td className={estilos['valor']}>{formatarValor(r.impostoRenda)}</td>
                  <td className={estilos['valor']}>{formatarValor(r.iof)}</td>
                  <td className={estilos['valor']}>{formatarValor(r.custos)}</td>
                  <td className={estilos['valor']}>{formatarValor(r.valorLiquido)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </section>
      )}
    </main>
  );
}
