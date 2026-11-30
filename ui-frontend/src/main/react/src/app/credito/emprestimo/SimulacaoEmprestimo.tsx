import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { useSuspenseQuery, useMutation } from '@tanstack/react-query';
import { Link } from 'react-router';
import { mensagemErro } from '../../../d5';
import { consultaPolitica, emprestimoApi, reais, percentual } from './emprestimo.api';
import type { Proposta } from './emprestimo.api';
import { ResultadoAnaliseCredito } from './ResultadoAnaliseCredito';
import estilos from './emprestimo.module.css';
export { loaderSimulacao as loader } from './emprestimo.api';
export function SimulacaoEmprestimo() {
  const { data: politica } = useSuspenseQuery(consultaPolitica);
  const [resultado, setResultado] = useState<Proposta>();
  const [erro, setErro] = useState('');
  const primeira = new Date();
  primeira.setDate(primeira.getDate() + politica.carenciaDias);
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<{ valor: string; meses: number; primeiroVencimento: string }>({
    defaultValues: {
      valor: '',
      meses: politica.mesesMinimos,
      primeiroVencimento: primeira.toISOString().slice(0, 10),
    },
  });
  const simulacao = useMutation({
    mutationFn: emprestimoApi.simular,
    onSuccess: (r) => {
      setResultado(r);
      setErro('');
    },
    onError: (e) => setErro(mensagemErro(e)),
  });
  return (
    <main className={estilos['tela']}>
      <h1>Contratar empréstimo</h1>
      <p>Empréstimo pessoal · Faça a sua simulação</p>
      <nav className={estilos['navegacao']}>
        <Link to="/credito/contrato-emprestimo/pesquisa">Meus contratos</Link>
        <Link to="/inicio">Início</Link>
      </nav>
      <div className={estilos['grade']}>
        <form
          className={estilos['cartao']}
          noValidate
          onSubmit={handleSubmit((d) => {
            setResultado(undefined);
            simulacao.mutate(d);
          })}
        >
          <h2>Simule seu empréstimo</h2>
          <label>
            Valor desejado (R$)
            <input
              inputMode="decimal"
              {...register('valor', {
                required: true,
                pattern: /^\d{1,15}([.,]\d{1,2})?$/,
                validate: (v) =>
                  Number(v.replace(',', '.')) >= Number(politica.valorMinimo) &&
                  Number(v.replace(',', '.')) <= Number(politica.valorMaximo),
              })}
            />
          </label>
          <label>
            Prazo em meses
            <input
              type="number"
              min={politica.mesesMinimos}
              max={politica.mesesMaximos}
              step="1"
              {...register('meses', {
                valueAsNumber: true,
                required: true,
                min: politica.mesesMinimos,
                max: politica.mesesMaximos,
                validate: Number.isInteger,
              })}
            />
          </label>
          <label>
            Primeiro vencimento
            <input
              type="date"
              min={primeira.toISOString().slice(0, 10)}
              {...register('primeiroVencimento', { required: true })}
            />
          </label>
          {Object.keys(errors).length > 0 && (
            <p role="alert" className={estilos['erro']}>
              Informe valor, prazo inteiro e primeiro vencimento dentro das condições.
            </p>
          )}
          <button disabled={simulacao.isPending} type="submit">
            {simulacao.isPending ? 'Calculando…' : 'Simular'}
          </button>
        </form>
        <aside className={estilos['cartao']}>
          <h2>Condições da modalidade</h2>
          <dl>
            <dt>Valor</dt>
            <dd>
              {reais(politica.valorMinimo)} a {reais(politica.valorMaximo)}
            </dd>
            <dt>Prazo</dt>
            <dd>
              {politica.mesesMinimos} a {politica.mesesMaximos} meses
            </dd>
            <dt>Taxa da faixa</dt>
            <dd>{percentual(politica.jurosMensais)} a.m.</dd>
            <dt>Comprometimento máximo</dt>
            <dd>{percentual(politica.comprometimentoMaximo)} da renda</dd>
            <dt>Validade da simulação</dt>
            <dd>{politica.validadeMinutos} minutos</dd>
            <dt>Carência mínima</dt>
            <dd>{politica.carenciaDias} dias</dd>
          </dl>
        </aside>
      </div>
      {erro && (
        <p role="alert" className={estilos['erro']}>
          {erro}
        </p>
      )}
      {resultado && (
        <ResultadoAnaliseCredito
          proposta={resultado}
          aoAtualizar={setResultado}
          aoNova={() => setResultado(undefined)}
        />
      )}
    </main>
  );
}
