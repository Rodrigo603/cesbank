import { useForm } from 'react-hook-form';
import type { Formato, PedidoSegundaVia } from './documento.api';
import estilos from './documento.module.css';
export function FormularioSegundaVia({
  formatos,
  ocupado,
  enviar,
}: {
  formatos: Formato[];
  ocupado: boolean;
  enviar: (p: PedidoSegundaVia) => void;
}) {
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<PedidoSegundaVia>({ defaultValues: { conta: '', transacao: '', formato: 'PDF' } });
  return (
    <form
      className={estilos['cartao']}
      noValidate
      onSubmit={handleSubmit((d) =>
        enviar({ conta: d.conta.trim(), transacao: d.transacao.trim(), formato: d.formato }),
      )}
    >
      <h2>Segunda via de comprovante</h2>
      <fieldset className={estilos['campos']} disabled={ocupado}>
        <label>
          Conta do comprovante
          <input {...register('conta', { validate: (v) => !!v.trim() })} />
        </label>
        <label>
          Identificador da transação
          <input {...register('transacao', { validate: (v) => !!v.trim() })} />
        </label>
        <label>
          Formato do comprovante
          <select {...register('formato')}>
            {formatos.map((f) => (
              <option key={f}>{f}</option>
            ))}
          </select>
        </label>
        <p>A segunda via preserva os dados da operação original, sem alterá-la.</p>
        {Object.keys(errors).length > 0 && (
          <p role="alert">Informe a conta e a transação do comprovante.</p>
        )}
        <button type="submit">{ocupado ? 'Emitindo…' : 'Emitir segunda via'}</button>
      </fieldset>
    </form>
  );
}
