import { useSuspenseQuery } from '@tanstack/react-query';
import { Link } from 'react-router';
import { clienteConsultas } from '../../../d5';
import { baseTransferencia, formatarValor } from '../transferencia/transferencia.api';
import estilos from '../transferencia/transferencia.module.css';
import { consultaContas, rotaLimitesConta } from './conta-bancaria.api';

export const loader = () => clienteConsultas.ensureQueryData(consultaContas);

export function ContasBancarias() {
  const { data } = useSuspenseQuery(consultaContas);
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
          <p>
            Os limites diário, por transação, noturno e de saque desta conta são consultados e
            alterados na configuração de limites, com confirmação por segundo fator. As
            transferências e os pagamentos de boleto respeitam os limites vigentes de lá.
          </p>
          <Link to={rotaLimitesConta(c.identificador)}>Ver e alterar limites</Link>
        </section>
      ))}
      <p>
        Tetos do sistema: diário {formatarValor(data.tetos.diario)}, por transação{' '}
        {formatarValor(data.tetos.porTransacao)} e entre 20h e 6h{' '}
        {formatarValor(data.tetos.noturno)}.
      </p>
    </main>
  );
}
