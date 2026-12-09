import { useState, useEffect } from 'react';
import { useForm } from 'react-hook-form';
import { useMutation, useQuery } from '@tanstack/react-query';
import { Link, useNavigate } from 'react-router';
import { clienteConsultas, mensagemErro } from '../../../d5';
import {
  consultaContasLiberacao,
  emprestimoApi,
  reais,
  percentual,
  dataLegivel,
} from './emprestimo.api';
import type { Proposta } from './emprestimo.api';
import estilos from './emprestimo.module.css';
export function ResultadoAnaliseCredito({
  proposta,
  aoAtualizar,
  aoNova,
}: {
  proposta: Proposta;
  aoAtualizar: (p: Proposta) => void;
  aoNova: () => void;
}) {
  const navegar = useNavigate();
  const [erro, setErro] = useState('');
  const [mostrarParcelas, setMostrarParcelas] = useState(false);
  const [agora, setAgora] = useState(Date.now());
  const contratoTerminal = ['CANCELADO', 'RECUSADO'].includes(proposta.situacaoContrato ?? '');
  const contas = useQuery({
    ...consultaContasLiberacao,
    enabled:
      proposta.situacao === 'APROVADA' &&
      !contratoTerminal &&
      agora < new Date(proposta.expiraEm).getTime(),
  });
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<{ conta: string; aceite: boolean }>({ defaultValues: { conta: '', aceite: false } });
  useEffect(() => {
    const timer = setInterval(() => setAgora(Date.now()), 1000);
    return () => clearInterval(timer);
  }, []);
  useEffect(() => {
    reset({ conta: '', aceite: false });
    setErro('');
  }, [proposta, reset]);
  const analisar = useMutation({
    mutationFn: () => emprestimoApi.analisar(proposta.identificador),
    onSuccess: aoAtualizar,
    onError: (e) => setErro(mensagemErro(e)),
  });
  const contratar = useMutation({
    mutationFn: ({ conta }: { conta: string }) =>
      emprestimoApi.contratar(proposta.identificador, conta, proposta.valor),
    onSuccess: async (c) => {
      await clienteConsultas.invalidateQueries({ queryKey: ['F9'] });
      await clienteConsultas.invalidateQueries({ queryKey: ['F002'] });
      navegar(`/credito/contrato-emprestimo/${c.identificador}/visualizacao`);
    },
    onError: (e) => setErro(mensagemErro(e)),
  });
  const expirada = agora >= new Date(proposta.expiraEm).getTime();
  const recusada = proposta.situacao === 'RECUSADA';
  return (
    <section className={estilos['cartao']} aria-label="Resultado da simulação">
      <h2>{recusada ? 'Proposta recusada' : 'Resultado da simulação'}</h2>
      <div className={estilos['grade']}>
        <div>
          <p>Parcela mensal</p>
          <p className={estilos['destaque']}>
            {proposta.meses}× {reais(proposta.parcela)}
          </p>
        </div>
        <div>
          <p>Custo efetivo total</p>
          <p className={estilos['destaque']}>{percentual(proposta.cetMensal)} a.m.</p>
        </div>
      </div>
      <dl>
        <dt>Valor solicitado ou ofertado</dt>
        <dd>{reais(proposta.valor)}</dd>
        <dt>Valor líquido a liberar</dt>
        <dd>{reais(proposta.liquido)}</dd>
        <dt>Taxa nominal</dt>
        <dd>{percentual(proposta.jurosMensais)} a.m.</dd>
        <dt>CET anual</dt>
        <dd>{percentual(proposta.cetAnual)} a.a.</dd>
        <dt>Tarifa</dt>
        <dd>{reais(proposta.tarifa)}</dd>
        <dt>Tributo</dt>
        <dd>{reais(proposta.tributo)}</dd>
        <dt>Total das parcelas</dt>
        <dd>{reais(proposta.total)}</dd>
        <dt>Válida até</dt>
        <dd>{new Date(proposta.expiraEm).toLocaleString('pt-BR')}</dd>
      </dl>
      <p className={estilos['aviso']}>
        Parcelas calculadas pelo sistema francês (Price). O CET considera o valor líquido, os
        tributos e a tarifa desta proposta.
      </p>
      {proposta.decisao && (
        <p className={recusada ? estilos['erro'] : estilos['sucesso']}>{proposta.decisao.motivo}</p>
      )}
      {proposta.decisao?.resultado === 'REDUZIDO' && (
        <p className={estilos['aviso']}>
          O valor foi reduzido. Confira o novo valor, o líquido e o CET antes de aceitar.
        </p>
      )}
      {proposta.contratoAssociado && (
        <p>
          <Link
            to={`/credito/contrato-emprestimo/${encodeURIComponent(proposta.contratoAssociado)}/visualizacao`}
          >
            {contratoTerminal ? 'Ver contrato' : 'Ver contrato e opções de cancelamento'}
          </Link>
        </p>
      )}
      {proposta.situacaoContrato === 'CANCELADO' && (
        <p role="status">
          Este contrato foi cancelado. Faça uma nova simulação para solicitar crédito.
        </p>
      )}
      {proposta.situacaoContrato === 'RECUSADO' && !recusada && (
        <p role="status">Este contrato foi recusado e não permite liberação.</p>
      )}
      {expirada && (
        <p role="alert" className={estilos['erro']}>
          A simulação expirou. Faça uma nova simulação.
        </p>
      )}
      {erro && (
        <p role="alert" className={estilos['erro']}>
          {erro}
        </p>
      )}
      <div className={estilos['acoes']}>
        {proposta.situacao === 'SIMULADA' && (
          <button
            type="button"
            disabled={expirada || analisar.isPending}
            onClick={() => analisar.mutate()}
          >
            {analisar.isPending ? 'Analisando…' : 'Enviar proposta para análise'}
          </button>
        )}
        <button
          className={estilos['secundario']}
          type="button"
          onClick={() => setMostrarParcelas((v) => !v)}
        >
          {mostrarParcelas ? 'Ocultar parcelas' : 'Ver parcelas'}
        </button>
        <button
          className={estilos['secundario']}
          type="button"
          disabled={contratar.isPending}
          onClick={aoNova}
        >
          Nova simulação
        </button>
      </div>
      {mostrarParcelas && (
        <div className={estilos['rolagem']}>
          <table>
            <caption>Cronograma da proposta</caption>
            <thead>
              <tr>
                <th>Número</th>
                <th>Vencimento</th>
                <th>Parcela</th>
                <th>Juros</th>
                <th>Amortização</th>
              </tr>
            </thead>
            <tbody>
              {proposta.parcelas.map((p) => (
                <tr key={p.numero}>
                  <td>{p.numero}</td>
                  <td>{dataLegivel(p.vencimento)}</td>
                  <td>{reais(p.valor)}</td>
                  <td>{reais(p.juros)}</td>
                  <td>{reais(p.amortizacao)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
      {proposta.situacao === 'APROVADA' && !expirada && !contratoTerminal && (
        <form noValidate onSubmit={handleSubmit((d) => contratar.mutate(d))}>
          <h3>Confirme a contratação</h3>
          <label>
            Conta de liberação
            <select
              disabled={contas.isFetching || contas.isError || !contas.data?.length}
              {...register('conta', {
                required: true,
                validate: (valor) =>
                  contas.data?.some((conta) => conta.identificador === valor) === true,
              })}
            >
              <option value="">Selecione sua conta</option>
              {!contas.isError &&
                contas.data?.map((conta) => (
                  <option key={conta.identificador} value={conta.identificador}>
                    Agência {conta.agencia} · Conta {conta.numero}
                  </option>
                ))}
            </select>
          </label>
          {contas.isFetching && <p role="status">Carregando suas contas…</p>}
          {contas.isError && (
            <div role="alert">
              <p>{mensagemErro(contas.error)}</p>
              <button
                type="button"
                disabled={contas.isFetching}
                onClick={() => void contas.refetch()}
              >
                Tentar carregar contas novamente
              </button>
            </div>
          )}
          {contas.isSuccess && !contas.isFetching && contas.data.length === 0 && (
            <p role="status">Nenhuma conta ativa disponível para liberação.</p>
          )}
          <p>
            A conta será validada quanto à titularidade, à instituição e à situação antes da
            liberação.
          </p>
          <label>
            <span>
              <input type="checkbox" {...register('aceite', { required: true })} /> Aceito o valor
              atual de {reais(proposta.valor)}, o líquido de {reais(proposta.liquido)} e o CET
              informado.
            </span>
          </label>
          {Object.keys(errors).length > 0 && (
            <p className={estilos['erro']} role="alert">
              Informe sua conta e confirme o aceite da oferta atual.
            </p>
          )}
          <button
            type="submit"
            disabled={
              contratar.isPending || contas.isFetching || contas.isError || !contas.data?.length
            }
          >
            {contratar.isPending ? 'Confirmando liberação…' : 'Confirmar contratação'}
          </button>
        </form>
      )}
    </section>
  );
}
