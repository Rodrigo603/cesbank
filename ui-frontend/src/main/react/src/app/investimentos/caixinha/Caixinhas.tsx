import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { useState } from 'react';
import { useForm } from 'react-hook-form';
import { Link } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import { formatarValor } from '../../operacoesbancarias/transferencia/transferencia.api';
import estilos from '../investimento.module.css';
import {
  type Caixinha,
  atualizarCaixinhas,
  caixinhaApi,
  consultaCaixinhas,
  progressoMeta,
  valorTexto,
} from './caixinha.api';

export const loader = () => clienteConsultas.ensureQueryData(consultaCaixinhas);

const VALOR = /^\d{1,13}([.,]\d{1,2})?$/;
const normalizar = (v: string) => v.trim().replace(',', '.');
const dinheiro = (v: number | string) => formatarValor(valorTexto(v));

interface NovaCaixinha {
  conta: string;
  nome: string;
  meta: string;
}

function CartaoCaixinha({ caixinha, numeroConta }: { caixinha: Caixinha; numeroConta: string }) {
  const { publicar } = useNotificacoes();
  const [valor, setValor] = useState('');
  const progresso = progressoMeta(caixinha);
  const valido = VALOR.test(valor.trim()) && Number(normalizar(valor)) > 0;
  const operar = useMutation({
    mutationFn: async (acao: 'guardar' | 'retirar' | 'encerrar') => {
      if (acao === 'encerrar') {
        const r = await caixinhaApi.encerrar(caixinha.identificador);
        return `Caixinha encerrada. ${dinheiro(r.valor)} voltaram para a conta.`;
      }
      await caixinhaApi[acao](caixinha.identificador, normalizar(valor));
      return acao === 'guardar' ? 'Valor guardado na caixinha' : 'Valor retirado para a conta';
    },
    onSuccess: async (mensagem) => {
      setValor('');
      await atualizarCaixinhas();
      publicar('sucesso', mensagem);
    },
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  return (
    <section className={estilos['cartao']} aria-label={'Caixinha ' + caixinha.nome}>
      <h2>
        {caixinha.nome} {caixinha.encerrada && <small>(encerrada)</small>}
      </h2>
      <p>
        Saldo: <strong>{dinheiro(caixinha.saldo)}</strong> · Rendimento:{' '}
        {dinheiro(caixinha.rendimento)}
      </p>
      <p>
        Conta {numeroConta} · Rende 100% do CDI por dia útil · Apurado até{' '}
        {caixinha.apuradoAte.split('-').reverse().join('/')}
      </p>
      {progresso !== null && caixinha.meta !== null && (
        <div>
          <progress max={100} value={progresso} aria-label="Progresso da meta" /> {progresso}% de{' '}
          {dinheiro(caixinha.meta)}
        </div>
      )}
      {!caixinha.encerrada && (
        <div className={estilos['acoes']}>
          <label>
            Valor (R$){' '}
            <input
              value={valor}
              onChange={(e) => setValor(e.target.value)}
              inputMode="decimal"
              placeholder="0,00"
            />
          </label>
          <button
            type="button"
            disabled={!valido || operar.isPending}
            onClick={() => operar.mutate('guardar')}
          >
            Guardar
          </button>
          <button
            type="button"
            className={estilos['secundario']}
            disabled={!valido || operar.isPending}
            onClick={() => operar.mutate('retirar')}
          >
            Retirar
          </button>
          <button
            type="button"
            className={estilos['secundario']}
            disabled={operar.isPending}
            onClick={() => {
              if (window.confirm('Encerrar a caixinha e devolver todo o saldo para a conta?'))
                operar.mutate('encerrar');
            }}
          >
            Encerrar
          </button>
        </div>
      )}
      {caixinha.movimentos.length > 0 && (
        <table className={estilos['tabela']}>
          <thead>
            <tr>
              <th>Data</th>
              <th>Movimento</th>
              <th>Valor</th>
            </tr>
          </thead>
          <tbody>
            {caixinha.movimentos.map((m, i) => (
              <tr key={i}>
                <td>{new Date(m.instante).toLocaleString('pt-BR')}</td>
                <td>{m.tipo === 'GUARDAR' ? 'Guardado' : 'Retirado'}</td>
                <td>{dinheiro(m.valor)}</td>
              </tr>
            ))}
          </tbody>
        </table>
      )}
    </section>
  );
}

export function Caixinhas() {
  const { data } = useSuspenseQuery(consultaCaixinhas);
  const { publicar } = useNotificacoes();
  const contas = data.contas.projecoes.filter((c) => c.ativa);
  const numero = (id: string) => contas.find((c) => c.identificador === id)?.numero ?? id;
  const { register, handleSubmit, reset, formState } = useForm<NovaCaixinha>({
    defaultValues: { conta: contas[0]?.identificador ?? '', nome: '', meta: '' },
  });
  const criar = useMutation({
    mutationFn: (f: NovaCaixinha) =>
      caixinhaApi.criar({
        conta: f.conta,
        nome: f.nome.trim(),
        meta: f.meta.trim() ? normalizar(f.meta) : null,
      }),
    onSuccess: async () => {
      reset({ conta: contas[0]?.identificador ?? '', nome: '', meta: '' });
      await atualizarCaixinhas();
      publicar('sucesso', 'Caixinha criada');
    },
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  const total = data.caixinhas.reduce((s, c) => s + Number(c.saldo), 0);
  return (
    <main className={estilos['tela']}>
      <h1>Caixinhas</h1>
      <div className={estilos['acoes']}>
        <Link to="/investimentos/aplicacao/pesquisa">Meus investimentos</Link>
      </div>
      <p>
        Separe dinheiro por objetivo. O saldo rende 100% do CDI a cada dia útil e pode ser retirado
        a qualquer momento. Total guardado: <strong>{dinheiro(total)}</strong>
      </p>
      <section className={estilos['cartao']} aria-labelledby="titulo-nova-caixinha">
        <h2 id="titulo-nova-caixinha">Nova caixinha</h2>
        <form onSubmit={handleSubmit((f) => criar.mutate(f))}>
          <label>
            Conta{' '}
            <select {...register('conta', { required: true })}>
              {contas.map((c) => (
                <option key={c.identificador} value={c.identificador}>
                  {c.numero} — {formatarValor(c.saldo)}
                </option>
              ))}
            </select>
          </label>{' '}
          <label>
            Nome{' '}
            <input
              {...register('nome', {
                required: 'Informe o nome',
                maxLength: { value: 40, message: 'Até 40 caracteres' },
              })}
              placeholder="Ex.: Viagem"
            />
          </label>{' '}
          <label>
            Meta (opcional){' '}
            <input
              {...register('meta', {
                validate: (v) =>
                  !v.trim() ||
                  (VALOR.test(v.trim()) && Number(normalizar(v)) > 0) ||
                  'Meta inválida',
              })}
              inputMode="decimal"
              placeholder="0,00"
            />
          </label>{' '}
          <button type="submit" disabled={criar.isPending}>
            Criar caixinha
          </button>
          {(formState.errors.nome || formState.errors.meta) && (
            <p className={estilos['erroCampo']} role="alert">
              {formState.errors.nome?.message ?? formState.errors.meta?.message}
            </p>
          )}
        </form>
      </section>
      {data.caixinhas.length === 0 ? (
        <p>Você ainda não tem caixinhas.</p>
      ) : (
        data.caixinhas.map((c) => (
          <CartaoCaixinha key={c.identificador} caixinha={c} numeroConta={numero(c.conta)} />
        ))
      )}
    </main>
  );
}
