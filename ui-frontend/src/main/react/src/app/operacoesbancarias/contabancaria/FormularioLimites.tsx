import { useForm } from 'react-hook-form';
import { formatarValor, normalizarValor } from '../transferencia/transferencia.api';
import estilos from '../transferencia/transferencia.module.css';
import type { Limites } from './conta-bancaria.api';

interface Props {
  atuais: Limites;
  tetos: Limites;
  ocupado: boolean;
  enviar: (limites: Limites) => void;
}
function maior(a: string, b: string): boolean {
  const [ia, da = '00'] = a.split('.');
  const [ib, db = '00'] = b.split('.');
  if (ia.length !== ib.length) return ia.length > ib.length;
  return ia + da > ib + db;
}
export function FormularioLimites({ atuais, tetos, ocupado, enviar }: Props) {
  const {
    register,
    handleSubmit,
    getValues,
    formState: { errors },
  } = useForm<Limites>({ defaultValues: atuais });
  const regra = (campo: keyof Limites) => (v: string) => {
    const valor = normalizarValor(v);
    if (!valor) return 'Informe um valor com até duas casas decimais';
    if (maior(valor, tetos[campo])) return 'Acima do teto de ' + formatarValor(tetos[campo]);
    const diario = normalizarValor(getValues('diario')) ?? '0.00';
    const porTransacao = normalizarValor(getValues('porTransacao')) ?? '0.00';
    if (campo === 'porTransacao' && maior(valor, diario)) return 'Não pode superar o diário';
    if (campo === 'noturno' && maior(valor, porTransacao))
      return 'Não pode superar o por transação';
    return true;
  };
  const campos: [keyof Limites, string][] = [
    ['diario', 'Limite diário'],
    ['porTransacao', 'Limite por transação'],
    ['noturno', 'Limite noturno (20h às 6h)'],
  ];
  return (
    <form
      noValidate
      onSubmit={handleSubmit((d) =>
        enviar({
          diario: normalizarValor(d.diario) ?? d.diario,
          porTransacao: normalizarValor(d.porTransacao) ?? d.porTransacao,
          noturno: normalizarValor(d.noturno) ?? d.noturno,
        }),
      )}
    >
      <fieldset className={estilos['campos']} disabled={ocupado}>
        {campos.map(([campo, rotulo]) => (
          <label key={campo}>
            {rotulo} (teto {formatarValor(tetos[campo])})
            <input inputMode="decimal" {...register(campo, { validate: regra(campo) })} />
            {errors[campo] && (
              <span className={estilos['erroCampo']}>{errors[campo]?.message}</span>
            )}
          </label>
        ))}
      </fieldset>
      <div className={estilos['acoes']}>
        <button type="submit" disabled={ocupado}>
          Salvar limites
        </button>
      </div>
    </form>
  );
}
