import { useMutation } from '@tanstack/react-query';
import { useState } from 'react';
import { mensagemErro } from '../../../d5';
import estilos from '../cartoes.module.css';
import { formatarCiclo, formatarData, formatarMoeda } from '../formatacao';
import { atualizarFaturas, faturaApi, type Fatura, type FormaPagamento } from './fatura.api';

/** F011, RN005 e RN008: pagar o total, o mínimo ou um valor entre os dois. */
export function PagarFatura({ fatura }: { fatura: Fatura }) {
  const aPagar = Number(fatura.valorAPagar) > 0;
  const minimoPendente = Number(fatura.minimoAPagar) > 0;
  const [forma, definirForma] = useState<FormaPagamento>('TOTAL');
  const [valor, definirValor] = useState('');
  const [erro, definirErro] = useState('');
  const [aviso, definirAviso] = useState('');

  const pagamento = useMutation({
    mutationFn: () => faturaApi.pagar(fatura.identificador, forma, valor),
    onMutate: () => {
      definirErro('');
      definirAviso('');
    },
    onSuccess: async (paga) => {
      const ultimo = paga.pagamentos[paga.pagamentos.length - 1]!;
      definirAviso(
        `Pagamento de ${formatarMoeda(ultimo.valor)} debitado da sua conta. Ele é liquidado em ` +
          `${formatarData(ultimo.dataPrevistaLiquidacao)}, e só então o limite volta.`,
      );
      definirValor('');
      definirForma('TOTAL');
      await atualizarFaturas();
    },
    onError: (e) => definirErro(mensagemErro(e)),
  });

  const opcoes: { valor: FormaPagamento; rotulo: string }[] = [
    { valor: 'TOTAL', rotulo: `Total: ${formatarMoeda(fatura.valorAPagar)}` },
    ...(minimoPendente
      ? [{ valor: 'MINIMO' as const, rotulo: `Mínimo: ${formatarMoeda(fatura.minimoAPagar)}` }]
      : []),
    { valor: 'PARCIAL', rotulo: 'Outro valor' },
  ];

  return (
    <form
      className={estilos['cartao']}
      aria-label={`Pagar a fatura de ${formatarCiclo(fatura.ciclo)}`}
      noValidate
      onSubmit={(e) => {
        e.preventDefault();
        pagamento.mutate();
      }}
    >
      <h2>Pagar a fatura de {formatarCiclo(fatura.ciclo)}</h2>
      {fatura.situacao === 'EM_ATRASO' && (
        <p className={estilos['aviso']}>
          Esta fatura venceu em {formatarData(fatura.dataVencimento)} sem o pagamento do mínimo. A
          multa de 2% e os juros de mora de 1% ao mês entram na próxima fatura.
        </p>
      )}
      {aPagar ? (
        <p>
          Vence em {formatarData(fatura.dataVencimento)}. Falta pagar{' '}
          <strong>{formatarMoeda(fatura.valorAPagar)}</strong>
          {Number(fatura.valorEmProcessamento) > 0 &&
            `, além de ${formatarMoeda(fatura.valorEmProcessamento)} em processamento`}
          . O valor sai da sua conta no Cesbank na hora. O que ficar sem pagar vai para a próxima fatura com juros do rotativo de 12% ao mês.
        </p>
      ) : (
        <p>
          Os pagamentos registrados cobrem o total. {formatarMoeda(fatura.valorEmProcessamento)}{' '}
          ainda estão em processamento e o limite volta quando forem liquidados.
        </p>
      )}
      {aPagar && (
        <>
          <fieldset className={estilos['formas']}>
            <legend>Forma de pagamento</legend>
            {opcoes.map((opcao) => (
              <label key={opcao.valor} className={estilos['opcao']}>
                <input
                  type="radio"
                  name="forma"
                  value={opcao.valor}
                  checked={forma === opcao.valor}
                  onChange={() => definirForma(opcao.valor)}
                />
                {opcao.rotulo}
              </label>
            ))}
          </fieldset>
          {forma === 'PARCIAL' && (
            <label>
              Valor do pagamento (R$)
              <input
                inputMode="decimal"
                value={valor}
                onChange={(e) => definirValor(e.target.value)}
                placeholder={
                  minimoPendente ? `A partir de ${formatarMoeda(fatura.minimoAPagar)}` : ''
                }
              />
            </label>
          )}
        </>
      )}
      {erro && (
        <p role="alert" className={estilos['erro']}>
          {erro}
        </p>
      )}
      {aviso && (
        <p role="status" className={estilos['sucesso']}>
          {aviso}
        </p>
      )}
      {aPagar && (
        <div className={estilos['acoes']}>
          <button type="submit" disabled={pagamento.isPending}>
            {pagamento.isPending ? 'Registrando…' : 'Confirmar pagamento'}
          </button>
        </div>
      )}
    </form>
  );
}
