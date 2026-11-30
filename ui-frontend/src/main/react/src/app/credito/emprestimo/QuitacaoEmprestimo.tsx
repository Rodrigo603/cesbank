import { useEffect, useRef, useState } from 'react';
import { useForm } from 'react-hook-form';
import { useMutation } from '@tanstack/react-query';
import { clienteConsultas, mensagemErro } from '../../../d5';
import { emprestimoApi, reais } from './emprestimo.api';
import type { ModalidadeQuitacao, SimulacaoQuitacao } from './emprestimo.api';
import estilos from './emprestimo.module.css';
export function QuitacaoEmprestimo({
  identificador,
  aoFechar,
  aoConcluir,
}: {
  identificador: string;
  aoFechar: () => void;
  aoConcluir: () => void;
}) {
  const [cotacao, setCotacao] = useState<SimulacaoQuitacao>();
  const [erro, setErro] = useState('');
  const [comando, setComando] = useState(() => crypto.randomUUID());
  const modal = useRef<HTMLDivElement>(null);
  const {
    register,
    handleSubmit,
    watch,
    getValues,
    formState: { errors },
  } = useForm<{ modalidade: ModalidadeQuitacao; valor: string }>({
    defaultValues: { modalidade: 'TOTAL', valor: '0.00' },
  });
  useEffect(() => {
    const anterior = document.activeElement;
    modal.current?.focus();
    return () => {
      if (anterior instanceof HTMLElement) anterior.focus();
    };
  }, []);
  const calcular = useMutation({
    mutationFn: (d: { modalidade: ModalidadeQuitacao; valor: string }) =>
      emprestimoApi.simularQuitacao(
        identificador,
        d.modalidade,
        d.modalidade === 'TOTAL' ? '0.00' : d.valor,
        comando,
      ),
    onSuccess: (q) => {
      setCotacao(q);
      setErro('');
      setComando(crypto.randomUUID());
    },
    onError: (e) => setErro(mensagemErro(e)),
  });
  const confirmar = useMutation({
    mutationFn: () => {
      const d = getValues();
      return emprestimoApi.quitar(
        identificador,
        d.modalidade,
        d.modalidade === 'TOTAL' ? '0.00' : d.valor,
        comando,
        cotacao?.valorPagar ?? '0.00',
      );
    },
    onSuccess: async () => {
      await clienteConsultas.invalidateQueries({ queryKey: ['F9'] });
      aoConcluir();
    },
    onError: (e) => setErro(mensagemErro(e)),
  });
  const ocupado = calcular.isPending || confirmar.isPending;
  function teclado(e: React.KeyboardEvent<HTMLDivElement>) {
    if (e.key === 'Escape' && !ocupado) aoFechar();
    if (e.key === 'Tab') {
      const elementos = modal.current?.querySelectorAll<HTMLElement>(
        'button:not(:disabled),input:not(:disabled),select:not(:disabled)',
      );
      if (!elementos?.length) return;
      const primeiro = elementos[0],
        ultimo = elementos[elementos.length - 1];
      if (e.shiftKey && document.activeElement === primeiro) {
        e.preventDefault();
        ultimo?.focus();
      } else if (!e.shiftKey && document.activeElement === ultimo) {
        e.preventDefault();
        primeiro?.focus();
      }
    }
  }
  return (
    <div className={`${estilos['tela']} ${estilos['fundoModal']}`}>
      <div
        ref={modal}
        tabIndex={-1}
        onKeyDown={teclado}
        className={estilos['modal']}
        role="dialog"
        aria-modal="true"
        aria-labelledby="titulo-quitacao"
      >
        <h2 id="titulo-quitacao">Quitação antecipada</h2>
        <form
          noValidate
          onChange={() => setCotacao(undefined)}
          onSubmit={handleSubmit((d) => {
            setCotacao(undefined);
            calcular.mutate(d);
          })}
        >
          <label>
            Modalidade
            <select disabled={ocupado} {...register('modalidade')}>
              <option value="TOTAL">Quitação total</option>
              <option value="REDUZIR_PARCELA">Reduzir valor das parcelas</option>
              <option value="REDUZIR_PRAZO">Reduzir prazo</option>
            </select>
          </label>
          {watch('modalidade') !== 'TOTAL' && (
            <label>
              Principal que deseja amortizar (R$)
              <input
                disabled={ocupado}
                inputMode="decimal"
                {...register('valor', {
                  required: true,
                  pattern: /^\d{1,15}([.,]\d{1,2})?$/,
                  validate: (v) =>
                    getValues('modalidade') === 'TOTAL' || Number(v.replace(',', '.')) > 0,
                })}
              />
            </label>
          )}
          {errors.valor && (
            <p role="alert" className={estilos['erro']}>
              Informe um valor positivo de principal para amortização.
            </p>
          )}
          <button disabled={ocupado} type="submit">
            {calcular.isPending ? 'Calculando…' : 'Calcular quitação'}
          </button>
        </form>
        {cotacao && (
          <section className={estilos['aviso']}>
            <h3>Simulação de quitação</h3>
            <dl>
              <dt>Principal</dt>
              <dd>{reais(cotacao.principal)}</dd>
              <dt>Encargos incorridos</dt>
              <dd>{reais(cotacao.encargos)}</dd>
              <dt>Juros futuros excluídos</dt>
              <dd>{reais(cotacao.descontoJuros)}</dd>
              <dt>Valor a pagar</dt>
              <dd>
                <strong>{reais(cotacao.valorPagar)}</strong>
              </dd>
            </dl>
            <p>
              O valor será validado novamente na confirmação. A alteração do contrato ocorre após a
              confirmação do débito.
            </p>
            <button disabled={ocupado} type="button" onClick={() => confirmar.mutate()}>
              {confirmar.isPending ? 'Confirmando débito…' : 'Confirmar quitação'}
            </button>
          </section>
        )}
        {erro && (
          <p role="alert" className={estilos['erro']}>
            {erro}
          </p>
        )}
        <div className={estilos['acoes']}>
          <button
            className={estilos['secundario']}
            disabled={ocupado}
            type="button"
            onClick={aoFechar}
          >
            Fechar
          </button>
        </div>
      </div>
    </div>
  );
}
