import { useMutation, useSuspenseQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { clienteConsultas, mensagemErro, useNotificacoes } from '../../../d5';
import { baseTransferencia, formatarValor } from '../transferencia/transferencia.api';
import estilos from '../transferencia/transferencia.module.css';
import type { Limites } from './conta-bancaria.api';
import { atualizarContas, consultaContas, contaBancariaApi } from './conta-bancaria.api';
import { FormularioLimites } from './FormularioLimites';

export const loader = () => clienteConsultas.ensureQueryData(consultaContas);

export function ContasBancarias() {
  const { data } = useSuspenseQuery(consultaContas);
  const { publicar } = useNotificacoes();
  const acao = useMutation({
    mutationFn: ({ id, limites }: { id: string; limites: Limites }) =>
      contaBancariaApi.configurarLimites(id, limites),
    onSuccess: async () => {
      await atualizarContas();
      publicar('sucesso', 'Limites atualizados');
    },
    onError: (e) => publicar('erro', mensagemErro(e)),
  });
  return (
    <main className={estilos['tela']}>
      <h1>Minhas contas e limites</h1>
      <Link to={baseTransferencia + '/inclusao'}>Nova transferência</Link>
      {data.contas.length === 0 && <p>Nenhuma conta encontrada.</p>}
      {data.contas.map((c) => (
        <section key={c.identificador} className={estilos['cartao']}>
          <h2>
            Agência {c.agencia} · Conta {c.numero} ({c.tipoConta}){!c.ativa && ' — inativa'}
          </h2>
          <dl className={estilos['dados']}>
            <dt>Saldo</dt>
            <dd>{formatarValor(c.saldo, c.moeda)}</dd>
            <dt>Bloqueado</dt>
            <dd>{formatarValor(c.bloqueado, c.moeda)}</dd>
            <dt>Disponível</dt>
            <dd>{formatarValor(c.saldoDisponivel, c.moeda)}</dd>
          </dl>
          <FormularioLimites
            atuais={{
              diario: c.limiteDiario,
              porTransacao: c.limitePorTransacao,
              noturno: c.limiteNoturno,
            }}
            tetos={data.tetos}
            ocupado={acao.isPending}
            enviar={(limites) => acao.mutate({ id: c.identificador, limites })}
          />
        </section>
      ))}
    </main>
  );
}
