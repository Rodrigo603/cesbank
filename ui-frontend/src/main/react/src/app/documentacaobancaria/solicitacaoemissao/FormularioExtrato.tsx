import { useForm } from 'react-hook-form';
import type { Conta } from '../../operacoesbancarias/transferencia/transferencia.api';
import type { Natureza, PedidoExtrato, Referencias } from './documento.api';
import { haDozeMeses, rotuloTipoLancamento } from './documento.api';
import estilos from './documento.module.css';

interface Campos {
  conta: string;
  inicio: string;
  fim: string;
  tipos: string[];
  natureza: '' | Natureza;
}

export function FormularioExtrato({
  contas,
  referencias,
  ocupado,
  enviar,
}: {
  contas?: Conta[];
  referencias: Referencias;
  ocupado: boolean;
  enviar: (p: PedidoExtrato) => void;
}) {
  const padrao: Campos = { conta: '', inicio: '', fim: '', tipos: [], natureza: '' };
  const {
    register,
    watch,
    setValue,
    getValues,
    reset,
    handleSubmit,
    formState: { errors },
  } = useForm<Campos>({ defaultValues: padrao });
  const selecionados = watch('tipos');
  const periodoValido = () => {
    const { inicio, fim } = getValues();
    return (
      (!inicio && !fim) ||
      (!!inicio &&
        !!fim &&
        inicio <= fim &&
        inicio >= haDozeMeses(referencias.hoje) &&
        inicio >= haDozeMeses(fim))
    );
  };
  return (
    <form
      className={estilos['cartao']}
      noValidate
      onSubmit={handleSubmit((d) =>
        enviar({
          conta: d.conta.trim(),
          ...(d.inicio ? { inicio: d.inicio } : {}),
          ...(d.fim ? { fim: d.fim } : {}),
          tipos: d.tipos,
          ...(d.natureza ? { natureza: d.natureza } : {}),
          formato: 'PDF',
        }),
      )}
    >
      <fieldset className={estilos['campos']} disabled={ocupado}>
        <label>
          Conta
          {contas ? (
            <select {...register('conta', { required: true })}>
              <option value="">Selecione</option>
              {contas.map((c) => (
                <option key={c.identificador} value={c.identificador}>
                  Agência {c.agencia} · Conta {c.numero}
                </option>
              ))}
            </select>
          ) : (
            <input {...register('conta', { validate: (v) => !!v.trim() })} />
          )}
        </label>
        <div className={estilos['grade']}>
          <label>
            Data inicial
            <input type="date" {...register('inicio', { validate: periodoValido })} />
          </label>
          <label>
            Data final
            <input type="date" {...register('fim', { validate: periodoValido })} />
          </label>
        </div>
        <fieldset>
          <legend>Tipos de transação</legend>
          <div className={estilos['acoes']}>
            {referencias.tipos.map((t) => (
              <label className={estilos['opcao']} key={t}>
                <input
                  type="checkbox"
                  checked={selecionados.includes(t)}
                  onChange={(e) =>
                    setValue(
                      'tipos',
                      e.target.checked ? [...selecionados, t] : selecionados.filter((x) => x !== t),
                    )
                  }
                />
                {rotuloTipoLancamento(t)}
              </label>
            ))}
          </div>
          <p>Sem seleção, todos os tipos serão considerados.</p>
        </fieldset>
        <label>
          Natureza
          <select {...register('natureza')}>
            <option value="">Créditos e débitos</option>
            {referencias.naturezas.map((n) => (
              <option key={n} value={n}>
                {n === 'CREDITO' ? 'Crédito' : 'Débito'}
              </option>
            ))}
          </select>
        </label>
        <p>Informe as duas datas ou deixe ambas vazias para consultar os últimos 12 meses.</p>
        {Object.keys(errors).length > 0 && (
          <p role="alert">
            Confira a conta e o período: as duas datas são obrigatórias quando uma é informada, em
            ordem e dentro dos últimos 12 meses.
          </p>
        )}
        <div className={estilos['acoes']}>
          <button type="submit">{ocupado ? 'Consultando…' : 'Aplicar filtros'}</button>
          <button type="button" onClick={() => reset({ ...padrao, conta: getValues('conta') })}>
            Limpar filtros
          </button>
        </div>
      </fieldset>
    </form>
  );
}
