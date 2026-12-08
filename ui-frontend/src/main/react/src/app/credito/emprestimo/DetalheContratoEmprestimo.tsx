import { useState } from 'react';
import { useSuspenseQuery, useMutation } from '@tanstack/react-query';
import { useForm } from 'react-hook-form';
import { Link, useParams } from 'react-router';
import {
  consultaContrato,
  reais,
  situacaoLegivel,
  dataLegivel,
  emprestimoApi,
} from './emprestimo.api';
import { clienteConsultas, mensagemErro } from '../../../d5';
import { QuitacaoEmprestimo } from './QuitacaoEmprestimo';
import estilos from './emprestimo.module.css';
export { loaderContrato as loader } from './emprestimo.api';
export function DetalheContratoEmprestimo() {
  const { identificador } = useParams();
  if (!identificador) throw new Error('Contrato não informado.');
  const { data: c } = useSuspenseQuery(consultaContrato(identificador));
  const [quitar, setQuitar] = useState(false);
  const [erro, setErro] = useState('');
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<{ motivo: string }>();
  const cancelar = useMutation({
    mutationFn: ({ motivo }: { motivo: string }) => emprestimoApi.cancelar(identificador, motivo),
    onSuccess: async () => {
      await clienteConsultas.invalidateQueries({ queryKey: ['F9'] });
    },
    onError: (e) => setErro(mensagemErro(e)),
  });
  return (
    <main className={estilos['tela']}>
      <h1>Contrato {c.identificador}</h1>
      <nav className={estilos['navegacao']}>
        <Link to="/credito/contrato-emprestimo/pesquisa">Meus contratos</Link>
        <Link to="/credito/proposta-credito/inclusao">Nova simulação</Link>
      </nav>
      <div className={estilos['grade']}>
        <section className={estilos['cartao']}>
          <h2>Condições contratadas</h2>
          <dl>
            <dt>Valor contratado</dt>
            <dd>{reais(c.valor)}</dd>
            <dt>Conta vinculada</dt>
            <dd>{c.conta ?? 'Ainda não vinculada'}</dd>
            <dt>Situação</dt>
            <dd>
              <span className={estilos['estado']}>{situacaoLegivel(c.situacao)}</span>
            </dd>
          </dl>
        </section>
        <section className={estilos['cartao']}>
          <h2>Saldo do empréstimo</h2>
          {['EM_ANALISE', 'APROVADO', 'RECUSADO', 'CANCELADO'].includes(c.situacao) && (
            <p>O crédito ainda não foi liberado.</p>
          )}
          <p className={estilos['destaque']}>{reais(c.saldoPrincipal)}</p>
          <p>
            Principal restante. A simulação de quitação detalha os encargos já incorridos e o
            desconto de juros futuros.
          </p>
          {['ATIVO', 'EM_ATRASO'].includes(c.situacao) && (
            <button type="button" onClick={() => setQuitar(true)}>
              Quitar antecipadamente
            </button>
          )}
        </section>
      </div>
      {['APROVADO', 'EM_ANALISE'].includes(c.situacao) && (
        <form className={estilos['cartao']} onSubmit={handleSubmit((d) => cancelar.mutate(d))}>
          <h2>Cancelar antes da liberação</h2>
          <label>
            Motivo do cancelamento
            <input
              {...register('motivo', { required: true, validate: (v) => v.trim().length > 0 })}
            />
          </label>
          {errors.motivo && (
            <p className={estilos['erro']} role="alert">
              Informe o motivo do cancelamento.
            </p>
          )}
          <button type="submit" disabled={cancelar.isPending}>
            Cancelar contrato
          </button>
        </form>
      )}
      {erro && (
        <p className={estilos['erro']} role="alert">
          {erro}
        </p>
      )}
      {c.situacao === 'EM_ATRASO' && (
        <p className={estilos['aviso']}>
          Há parcelas em atraso. A cobrança considera multa e mora até a liquidação.
        </p>
      )}
      <section className={estilos['cartao']}>
        <h2>Cronograma de parcelas</h2>
        <div className={estilos['rolagem']}>
          <table>
            <thead>
              <tr>
                <th>Número</th>
                <th>Vencimento</th>
                <th>Valor</th>
                <th>Juros</th>
                <th>Amortização</th>
                <th>Situação</th>
              </tr>
            </thead>
            <tbody>
              {c.parcelas.map((p) => (
                <tr key={p.numero}>
                  <td>{p.numero}</td>
                  <td>{dataLegivel(p.vencimento)}</td>
                  <td>{reais(p.valor)}</td>
                  <td>{reais(p.juros)}</td>
                  <td>{reais(p.amortizacao)}</td>
                  <td>{situacaoLegivel(p.situacao)}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </section>
      <section className={estilos['cartao']}>
        <h2>Histórico de situação</h2>
        {c.historico.length === 0 ? (
          <p>Nenhum evento disponível.</p>
        ) : (
          <ol>
            {c.historico.map((h, i) => (
              <li key={`${h.instante}-${i}`}>
                <strong>{situacaoLegivel(h.situacao)}</strong> · {h.motivo} ·{' '}
                {new Date(h.instante).toLocaleString('pt-BR')}
              </li>
            ))}
          </ol>
        )}
      </section>
      {quitar && (
        <QuitacaoEmprestimo
          identificador={identificador}
          aoFechar={() => setQuitar(false)}
          aoConcluir={() => setQuitar(false)}
        />
      )}
    </main>
  );
}
